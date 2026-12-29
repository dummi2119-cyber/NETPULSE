package com.example.data.scanner

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class SmartHostHint(
    val ip: String,
    val friendlyName: String,
    val source: String
)

object SmartDiscovery {

    private val mdnsServices = listOf(
        "_http._tcp.",
        "_ssh._tcp.",
        "_googlecast._tcp.",
        "_smb._tcp.",
        "_printer._tcp.",
        "_airplay._tcp."
    )

    /**
     * Real SSDP / UPnP multicast discovery (239.255.255.250:1900).
     * Requires only normal INTERNET / ACCESS_WIFI_STATE permissions.
     */
    suspend fun discoverSsdp(timeoutMs: Int = 1800): Map<String, SmartHostHint> = withContext(Dispatchers.IO) {
        val found = ConcurrentHashMap<String, SmartHostHint>()
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                soTimeout = 450
                broadcast = true
            }
            val group = InetAddress.getByName("239.255.255.250")
            val query = buildString {
                append("M-SEARCH * HTTP/1.1\r\n")
                append("HOST: 239.255.255.250:1900\r\n")
                append("MAN: \"ssdp:discover\"\r\n")
                append("MX: 2\r\n")
                append("ST: ssdp:all\r\n\r\n")
            }.toByteArray(Charsets.UTF_8)

            val packet = DatagramPacket(query, query.size, group, 1900)
            socket.send(packet)

            val deadline = System.currentTimeMillis() + timeoutMs
            val buf = ByteArray(2048)
            while (System.currentTimeMillis() < deadline) {
                try {
                    val recv = DatagramPacket(buf, buf.size)
                    socket.receive(recv)
                    val ip = recv.address?.hostAddress ?: continue
                    val text = String(recv.data, 0, recv.length, Charsets.UTF_8)
                    val serverLine = extractHeader(text, "SERVER")
                    val stLine = extractHeader(text, "ST")
                    val friendly = inferFriendlyFromSsdp(serverLine, stLine)
                    if (friendly.isNotBlank() && !found.containsKey(ip)) {
                        found[ip] = SmartHostHint(ip = ip, friendlyName = friendly, source = "SSDP")
                    }
                } catch (_: Exception) {
                    // Per-receive timeout, continue until deadline
                }
            }
        } catch (_: Exception) {
            // Multicast may be unavailable on cellular/emulator networks
        } finally {
            socket?.close()
        }
        found
    }

    /**
     * Real Android NsdManager mDNS discovery across common LAN services.
     */
    suspend fun discoverMdns(context: Context, durationMs: Long = 2200L): Map<String, SmartHostHint> =
        withContext(Dispatchers.IO) {
            val found = ConcurrentHashMap<String, SmartHostHint>()
            val nsd = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
                ?: return@withContext found

            val listeners = mutableListOf<NsdManager.DiscoveryListener>()
            for (serviceType in mdnsServices) {
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(regType: String?) = Unit
                    override fun onServiceFound(service: NsdServiceInfo?) {
                        service ?: return
                        try {
                            @Suppress("DEPRECATION")
                            nsd.resolveService(service, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(info: NsdServiceInfo?, errorCode: Int) = Unit
                                override fun onServiceResolved(info: NsdServiceInfo?) {
                                    @Suppress("DEPRECATION")
                                    val ip = info?.host?.hostAddress ?: return
                                    val name = info.serviceName
                                        ?.replace("\\032", " ")
                                        ?.trim()
                                        .orEmpty()
                                    if (name.isNotBlank()) {
                                        val cleanLabel = formatServiceLabel(serviceType, name)
                                        found.putIfAbsent(
                                            ip,
                                            SmartHostHint(ip = ip, friendlyName = cleanLabel, source = "mDNS")
                                        )
                                    }
                                }
                            })
                        } catch (_: Exception) {
                            // Ignore busy resolver errors
                        }
                    }
                    override fun onServiceLost(service: NsdServiceInfo?) = Unit
                    override fun onDiscoveryStopped(serviceType: String?) = Unit
                    override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
                    override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
                }
                try {
                    nsd.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                    listeners.add(listener)
                } catch (_: Exception) {
                    // Ignore unsupported service types
                }
            }

            delay(durationMs)

            listeners.forEach { listener ->
                try {
                    nsd.stopServiceDiscovery(listener)
                } catch (_: Exception) {
                    // Already stopped
                }
            }
            found
        }

    /**
     * Real Wake-on-LAN UDP magic packet sender (port 9 broadcast).
     */
    suspend fun sendWakeOnLan(rawMac: String, broadcastIp: String = "255.255.255.255"): Result<String> =
        withContext(Dispatchers.IO) {
            val cleaned = rawMac.trim().uppercase(Locale.US)
                .replace("-", ":")
                .replace(".", ":")
            val parts = cleaned.split(":")
            if (parts.size != 6 || parts.any { it.length != 2 || it.toIntOrNull(16) == null }) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter a valid MAC address (e.g. AA:BB:CC:DD:EE:FF).")
                )
            }
            val macBytes = ByteArray(6) { i -> parts[i].toInt(16).toByte() }
            val magicPacket = ByteArray(6 + 16 * 6)
            for (i in 0 until 6) magicPacket[i] = 0xFF.toByte()
            for (i in 6 until magicPacket.size step 6) {
                System.arraycopy(macBytes, 0, magicPacket, i, 6)
            }

            val safeBroadcast = broadcastIp.trim().ifBlank { "255.255.255.255" }
            try {
                val targetAddr = InetAddress.getByName(safeBroadcast)
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    socket.send(DatagramPacket(magicPacket, magicPacket.size, InetSocketAddress(targetAddr, 9)))
                    socket.send(DatagramPacket(magicPacket, magicPacket.size, InetSocketAddress(targetAddr, 7)))
                }
                Result.success("Magic packet sent to $cleaned ($safeBroadcast)")
            } catch (e: Exception) {
                Result.failure(IllegalArgumentException("Wake-on-LAN failed: ${e.localizedMessage ?: "Socket error"}"))
            }
        }

    private fun extractHeader(response: String, headerName: String): String {
        val prefix = "$headerName:"
        return response.lineSequence()
            .firstOrNull { it.trim().startsWith(prefix, ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            .orEmpty()
    }

    private fun inferFriendlyFromSsdp(server: String, st: String): String {
        val combined = "$server $st".lowercase(Locale.US)
        return when {
            combined.contains("chromecast") || combined.contains("eureka") -> "Google Cast / TV"
            combined.contains("samsung") -> "Samsung Smart Device"
            combined.contains("lg") || combined.contains("webos") -> "LG Smart TV"
            combined.contains("roku") -> "Roku Media Player"
            combined.contains("sonos") -> "Sonos Speaker"
            combined.contains("hue") || combined.contains("philips") -> "Philips Hue Bridge"
            combined.contains("synology") -> "Synology NAS"
            combined.contains("qnap") -> "QNAP NAS"
            combined.contains("printer") || combined.contains("epson") || combined.contains("hp ") -> "Network Printer"
            combined.contains("internetgatewaydevice") -> "Router / UPnP Gateway"
            combined.contains("mediaserver") || combined.contains("dlna") -> "DLNA Media Server"
            server.isNotBlank() -> server.substringBefore(" ").take(28)
            else -> ""
        }
    }

    private fun formatServiceLabel(serviceType: String, name: String): String {
        val suffix = when {
            serviceType.contains("googlecast") -> "Cast"
            serviceType.contains("printer") -> "Printer"
            serviceType.contains("smb") -> "SMB"
            serviceType.contains("ssh") -> "SSH"
            serviceType.contains("airplay") -> "AirPlay"
            else -> ""
        }
        val cleanName = name.take(26)
        return if (suffix.isNotBlank() && !cleanName.contains(suffix, ignoreCase = true)) {
            "$cleanName ($suffix)"
        } else {
            cleanName
        }
    }
}
