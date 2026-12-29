package com.example.data.scanner

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.example.data.model.DeviceRole
import com.example.data.model.DiscoveredHost
import com.example.data.model.LocalNetworkInfo
import com.example.data.model.WifiDiagnostics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

sealed interface LanDiscoveryEvent {
    data class Started(val subnetCidr: String, val totalHosts: Int) : LanDiscoveryEvent
    data class Progress(val scanned: Int, val total: Int, val currentIp: String) : LanDiscoveryEvent
    data class HostFound(val host: DiscoveredHost) : LanDiscoveryEvent
    data class Finished(val foundCount: Int, val durationMs: Long, val cancelled: Boolean) : LanDiscoveryEvent
    data class Error(val message: String) : LanDiscoveryEvent
}

object LanDiscoveryScanner {

    private val probePorts = listOf(80, 443, 22, 445, 53, 8080, 548, 8008, 631, 554)

    fun readLocalNetworkInfo(context: Context): LocalNetworkInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Connected"
        }

        val dnsServers = linkProps?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?.distinct()
            .orEmpty()

        val gateway = linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress

        // Try LinkProperties IPv4 address first
        val linkIpv4 = linkProps?.linkAddresses
            ?.firstOrNull { it.address is Inet4Address && !it.address.isLoopbackAddress }

        if (linkIpv4 != null) {
            val ip = linkIpv4.address.hostAddress ?: "—"
            val prefix = linkIpv4.prefixLength.coerceIn(8, 30)
            val subnet = computeSlash24Cidr(ip)
            val fallbackGateway = gateway ?: deriveGatewayHint(ip)
            return LocalNetworkInfo(
                interfaceName = linkProps.interfaceName ?: "wlan0",
                localIp = ip,
                prefixLength = prefix,
                subnetCidr = subnet,
                gatewayHint = fallbackGateway,
                dnsServers = dnsServers,
                transportLabel = transport,
                isConnected = true
            )
        }

        // Fallback to enumerating NetworkInterfaces
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (ifaceAddr in iface.interfaceAddresses) {
                    val addr = ifaceAddr.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        return LocalNetworkInfo(
                            interfaceName = iface.name,
                            localIp = ip,
                            prefixLength = ifaceAddr.networkPrefixLength.toInt().coerceIn(8, 30),
                            subnetCidr = computeSlash24Cidr(ip),
                            gatewayHint = gateway ?: deriveGatewayHint(ip),
                            dnsServers = dnsServers,
                            transportLabel = transport,
                            isConnected = true
                        )
                    }
                }
            }
            LocalNetworkInfo(
                transportLabel = transport,
                dnsServers = dnsServers,
                isConnected = caps != null
            )
        } catch (_: Exception) {
            LocalNetworkInfo(transportLabel = transport, isConnected = caps != null)
        }
    }

    fun discoverSubnet(context: Context, localInfo: LocalNetworkInfo): Flow<LanDiscoveryEvent> = channelFlow {
        if (!localInfo.isConnected || localInfo.localIp == "—" || !localInfo.localIp.contains(".")) {
            send(LanDiscoveryEvent.Error("Connect to a Wi-Fi or local network to discover hosts."))
            return@channelFlow
        }

        val octets = localInfo.localIp.split(".")
        if (octets.size != 4) {
            send(LanDiscoveryEvent.Error("Unsupported IPv4 address format: ${localInfo.localIp}"))
            return@channelFlow
        }

        val basePrefix = "${octets[0]}.${octets[1]}.${octets[2]}"
        val hostsToScan = (1..254).map { "$basePrefix.$it" }
        val total = hostsToScan.size
        val startMs = System.currentTimeMillis()
        var foundCount = 0
        var scannedCount = 0

        send(LanDiscoveryEvent.Started("$basePrefix.0/24", total))

        val semaphore = Semaphore(32)
        val lock = Any()
        val smartHints = java.util.concurrent.ConcurrentHashMap<String, SmartHostHint>()

        try {
            coroutineScope {
                val ssdpJob = async(Dispatchers.IO) {
                    SmartDiscovery.discoverSsdp(timeoutMs = 2000).forEach { (ip, hint) ->
                        smartHints.putIfAbsent(ip, hint)
                    }
                }
                val mdnsJob = async(Dispatchers.IO) {
                    SmartDiscovery.discoverMdns(context, durationMs = 2200L).forEach { (ip, hint) ->
                        smartHints[ip] = hint
                    }
                }
                val sweepJobs = hostsToScan.map { ip ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val host = probeLanHost(
                                ip = ip,
                                isSelf = ip == localInfo.localIp,
                                isGateway = ip == localInfo.gatewayHint
                            )
                            val done = synchronized(lock) {
                                scannedCount++
                                if (host != null) foundCount++
                                scannedCount
                            }
                            if (host != null) {
                                val hint = smartHints[ip]
                                val enriched = if (hint != null) {
                                    host.copy(hostname = hint.friendlyName, discoverySource = hint.source)
                                } else host
                                send(LanDiscoveryEvent.HostFound(enriched))
                            }
                            send(LanDiscoveryEvent.Progress(done, total, ip))
                        }
                    }
                }
                sweepJobs.awaitAll()
                ssdpJob.await()
                mdnsJob.await()

                // Emit updated friendly names for any hosts resolved by mDNS/SSDP slightly after TCP probe
                smartHints.forEach { (ip, hint) ->
                    val existingHint = probeLanHost(
                        ip = ip,
                        isSelf = ip == localInfo.localIp,
                        isGateway = ip == localInfo.gatewayHint
                    )
                    if (existingHint != null) {
                        send(
                            LanDiscoveryEvent.HostFound(
                                existingHint.copy(
                                    hostname = hint.friendlyName,
                                    discoverySource = hint.source
                                )
                            )
                        )
                    }
                }
            }
            send(
                LanDiscoveryEvent.Finished(
                    foundCount = foundCount,
                    durationMs = System.currentTimeMillis() - startMs,
                    cancelled = false
                )
            )
        } catch (_: kotlinx.coroutines.CancellationException) {
            send(
                LanDiscoveryEvent.Finished(
                    foundCount = foundCount,
                    durationMs = System.currentTimeMillis() - startMs,
                    cancelled = true
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    private fun probeLanHost(ip: String, isSelf: Boolean, isGateway: Boolean): DiscoveredHost? {
        val t0 = System.nanoTime()
        if (isSelf) {
            val hostname = try {
                InetAddress.getByName(ip).hostName
            } catch (_: Exception) {
                "This Android Device"
            }
            return DiscoveredHost(
                ip = ip,
                hostname = if (hostname == ip) "This Device" else hostname,
                latencyMs = 1L,
                openPorts = emptyList(),
                role = DeviceRole.MOBILE_DEVICE,
                isSelf = true,
                isGateway = isGateway
            )
        }

        val openPorts = mutableListOf<Int>()
        var reachable = try {
            InetAddress.getByName(ip).isReachable(280)
        } catch (_: Exception) {
            false
        }

        // Fast TCP connect probe on signature LAN ports (catches hosts that drop ICMP)
        for (port in probePorts) {
            if (isTcpPortOpen(ip, port, if (isGateway) 350 else 190)) {
                openPorts.add(port)
                reachable = true
                if (openPorts.size >= 4) break
            }
        }

        if (!reachable && !isGateway) return null

        val latencyMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
        val hostname = try {
            val canon = InetAddress.getByName(ip).canonicalHostName
            if (canon == ip) "" else canon
        } catch (_: Exception) {
            ""
        }

        val role = inferDeviceRole(openPorts, isGateway, hostname)
        return DiscoveredHost(
            ip = ip,
            hostname = hostname.ifBlank { role.label },
            latencyMs = latencyMs,
            openPorts = openPorts.sorted(),
            role = role,
            isSelf = false,
            isGateway = isGateway
        )
    }

    private fun isTcpPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun inferDeviceRole(openPorts: List<Int>, isGateway: Boolean, hostname: String): DeviceRole {
        val h = hostname.lowercase()
        return when {
            isGateway || h.contains("router") || h.contains("gateway") || 53 in openPorts -> DeviceRole.ROUTER
            631 in openPorts || h.contains("print") || h.contains("hp") || h.contains("epson") -> DeviceRole.PRINTER
            445 in openPorts || 548 in openPorts || h.contains("nas") || h.contains("synology") -> DeviceRole.FILE_SHARE
            8008 in openPorts || 554 in openPorts || h.contains("tv") || h.contains("chromecast") -> DeviceRole.CAST_MEDIA
            22 in openPorts -> DeviceRole.SSH_HOST
            80 in openPorts || 443 in openPorts || 8080 in openPorts -> DeviceRole.WEB_SERVER
            else -> DeviceRole.UNKNOWN
        }
    }

    private fun computeSlash24Cidr(ip: String): String {
        val parts = ip.split(".")
        return if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}.0/24" else ip
    }

    private fun deriveGatewayHint(ip: String): String {
        val parts = ip.split(".")
        return if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}.1" else "—"
    }

    @Suppress("DEPRECATION")
    fun readWifiDiagnostics(context: Context): WifiDiagnostics {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = cm?.activeNetwork
            val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
            val transportInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                caps?.transportInfo as? WifiInfo
            } else null

            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val info = transportInfo ?: wifiManager?.connectionInfo ?: return WifiDiagnostics()

            val rssi = info.rssi.takeIf { it in -126..-1 }
            val percent = rssi?.let {
                ((it + 100) * 2).coerceIn(0, 100)
            }
            val linkSpeed = info.linkSpeed.takeIf { it > 0 }
            val freq = info.frequency.takeIf { it > 0 }
            val band = when {
                freq == null -> "—"
                freq in 2400..2500 -> "2.4 GHz"
                freq in 4900..5900 -> "5 GHz"
                freq in 5925..7125 -> "6 GHz"
                else -> "${freq} MHz"
            }
            val quality = when {
                rssi == null -> "—"
                rssi >= -55 -> "Excellent"
                rssi >= -67 -> "Strong"
                rssi >= -75 -> "Fair"
                else -> "Weak"
            }
            WifiDiagnostics(
                rssiDbm = rssi,
                signalPercent = percent,
                linkSpeedMbps = linkSpeed,
                frequencyMhz = freq,
                bandLabel = band,
                qualityLabel = quality
            )
        } catch (_: Exception) {
            WifiDiagnostics()
        }
    }
}
