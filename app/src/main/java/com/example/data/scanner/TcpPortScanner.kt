package com.example.data.scanner

import com.example.data.model.LogSeverity
import com.example.data.model.PortScanResult
import com.example.data.model.PortState
import com.example.data.model.ScanEvent
import com.example.data.model.ScannerSettings
import com.example.data.model.TlsCertInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlin.coroutines.cancellation.CancellationException

object TcpPortScanner {

    fun sanitizeTargetInput(raw: String): String {
        return raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringBefore(":")
            .trim()
    }

    fun scan(
        rawTarget: String,
        ports: List<Int>,
        settings: ScannerSettings
    ): Flow<ScanEvent> = channelFlow {
        val target = sanitizeTargetInput(rawTarget)
        if (target.isBlank()) {
            send(ScanEvent.Error("Please enter a valid IP address or hostname."))
            return@channelFlow
        }
        if (ports.isEmpty()) {
            send(ScanEvent.Error("No ports selected to scan."))
            return@channelFlow
        }

        val startMs = System.currentTimeMillis()
        send(ScanEvent.Log("netpulse -sT -T4 ${if (settings.grabBanners) "-sV " else ""}$target", LogSeverity.PROMPT))

        val resolved = try {
            val addr = InetAddress.getByName(target)
            addr
        } catch (e: Exception) {
            send(ScanEvent.Error("Unable to resolve host '$target': ${e.localizedMessage ?: "DNS lookup failed"}"))
            return@channelFlow
        }

        val resolvedIp = resolved.hostAddress ?: target
        val hostname = try {
            val canon = resolved.canonicalHostName
            if (canon != resolvedIp && canon.isNotBlank()) canon else target
        } catch (_: Exception) {
            target
        }

        send(ScanEvent.Resolved(target, resolvedIp, hostname))
        send(ScanEvent.Log("Resolved $target -> $resolvedIp (${ports.size} TCP ports queued)", LogSeverity.INFO))

        val total = ports.size
        val scannedCounter = AtomicInteger(0)
        val openCounter = AtomicInteger(0)
        val closedCounter = AtomicInteger(0)
        val filteredCounter = AtomicInteger(0)

        val openResults = mutableListOf<PortScanResult>()
        val filteredResults = mutableListOf<PortScanResult>()
        val resultChannel = Channel<PortScanResult>(Channel.UNLIMITED)

        val collectorJob = launch {
            for (res in resultChannel) {
                when (res.state) {
                    PortState.OPEN -> {
                        openResults.add(res)
                        val bannerHint = if (res.banner.isNotBlank()) " | ${res.banner.take(42)}" else ""
                        send(
                            ScanEvent.Log(
                                "OPEN   ${res.port}/tcp  ${res.service}  (${res.latencyMs}ms)$bannerHint",
                                if (res.risk.penalty >= 18) LogSeverity.WARN else LogSeverity.SUCCESS
                            )
                        )
                        send(ScanEvent.Finding(res))
                    }
                    PortState.FILTERED -> {
                        filteredResults.add(res)
                        send(ScanEvent.Finding(res))
                    }
                    PortState.CLOSED -> Unit
                }
            }
        }

        val semaphore = Semaphore(settings.maxConcurrency.coerceIn(5, 100))
        var wasCancelled = false

        try {
            coroutineScope {
                val jobs = ports.map { port ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val res = probePort(resolvedIp, port, settings)
                            val scanned = scannedCounter.incrementAndGet()
                            when (res.state) {
                                PortState.OPEN -> openCounter.incrementAndGet()
                                PortState.CLOSED -> closedCounter.incrementAndGet()
                                PortState.FILTERED -> filteredCounter.incrementAndGet()
                            }
                            resultChannel.trySend(res)
                            send(
                                ScanEvent.Progress(
                                    scannedCount = scanned,
                                    totalCount = total,
                                    openCount = openCounter.get(),
                                    closedCount = closedCounter.get(),
                                    filteredCount = filteredCounter.get(),
                                    currentPort = port
                                )
                            )
                        }
                    }
                }
                jobs.awaitAll()
            }
        } catch (_: CancellationException) {
            wasCancelled = true
        } finally {
            resultChannel.close()
            collectorJob.join()
        }

        val sortedOpen = openResults.sortedBy { it.port }
        val sortedFiltered = filteredResults.sortedBy { it.port }
        val durationMs = System.currentTimeMillis() - startMs
        val score = PortKnowledgeBase.calculateSecurityScore(sortedOpen)

        val statusWord = if (wasCancelled) "aborted" else "complete"
        send(
            ScanEvent.Log(
                "Scan $statusWord in ${String.format(Locale.US, "%.2f", durationMs / 1000.0)}s — " +
                    "${sortedOpen.size} open, ${sortedFiltered.size} filtered, ${closedCounter.get()} closed",
                if (wasCancelled) LogSeverity.WARN else LogSeverity.PROMPT
            )
        )

        send(
            ScanEvent.Finished(
                resolvedIp = resolvedIp,
                hostname = hostname,
                durationMs = durationMs,
                totalPorts = total,
                openResults = sortedOpen,
                filteredResults = sortedFiltered,
                closedCount = closedCounter.get(),
                securityScore = score,
                cancelled = wasCancelled
            )
        )
    }.flowOn(Dispatchers.IO)

    private fun probePort(ip: String, port: Int, settings: ScannerSettings): PortScanResult {
        val def = PortKnowledgeBase.lookup(port)
        val timeout = settings.timeoutMs.coerceIn(250, 3000)
        val t0 = System.nanoTime()
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeout)
                val latencyMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)

                var banner = ""
                var tlsInfo: TlsCertInfo? = null

                if (settings.inspectTls && PortKnowledgeBase.isTlsPort(port)) {
                    tlsInfo = inspectTlsCertificate(ip, port, timeout.coerceAtLeast(1200))
                }

                if (settings.grabBanners) {
                    banner = grabBanner(socket, ip, port, timeout.coerceAtMost(900))
                }

                PortScanResult(
                    port = port,
                    state = PortState.OPEN,
                    service = def.service,
                    latencyMs = latencyMs,
                    banner = banner,
                    risk = def.risk,
                    description = def.description,
                    recommendation = def.recommendation,
                    tlsInfo = tlsInfo
                )
            }
        } catch (_: SocketTimeoutException) {
            PortScanResult(
                port = port,
                state = PortState.FILTERED,
                service = def.service,
                latencyMs = timeout.toLong(),
                risk = def.risk,
                description = def.description,
                recommendation = def.recommendation
            )
        } catch (e: ConnectException) {
            val msg = e.message?.lowercase(Locale.US).orEmpty()
            val state = if (msg.contains("refused") || msg.contains("reset")) PortState.CLOSED else PortState.FILTERED
            val latencyMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            PortScanResult(
                port = port,
                state = state,
                service = def.service,
                latencyMs = latencyMs,
                risk = def.risk,
                description = def.description,
                recommendation = def.recommendation
            )
        } catch (_: Exception) {
            val latencyMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            PortScanResult(
                port = port,
                state = PortState.CLOSED,
                service = def.service,
                latencyMs = latencyMs,
                risk = def.risk,
                description = def.description,
                recommendation = def.recommendation
            )
        }
    }

    private fun grabBanner(connectedSocket: Socket, host: String, port: Int, readTimeoutMs: Int): String {
        return try {
            connectedSocket.soTimeout = readTimeoutMs
            if (PortKnowledgeBase.isHttpLikePort(port)) {
                val writer = OutputStreamWriter(connectedSocket.getOutputStream(), Charsets.ISO_8859_1)
                writer.write("HEAD / HTTP/1.0\r\nHost: $host\r\nUser-Agent: NetPulse/1.0\r\n\r\n")
                writer.flush()
                val reader = BufferedReader(InputStreamReader(connectedSocket.getInputStream(), Charsets.ISO_8859_1))
                val statusLine = reader.readLine()?.trim().orEmpty()
                var serverHeader = ""
                repeat(12) {
                    val line = reader.readLine() ?: return@repeat
                    if (line.isBlank()) return@repeat
                    if (line.startsWith("Server:", ignoreCase = true)) {
                        serverHeader = line.substringAfter(":").trim()
                    }
                }
                val combined = listOf(statusLine, if (serverHeader.isNotBlank()) "Server: $serverHeader" else "")
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                sanitizeBanner(combined)
            } else if (port == 6379) {
                val writer = OutputStreamWriter(connectedSocket.getOutputStream(), Charsets.ISO_8859_1)
                writer.write("PING\r\n")
                writer.flush()
                val reader = BufferedReader(InputStreamReader(connectedSocket.getInputStream(), Charsets.ISO_8859_1))
                sanitizeBanner(reader.readLine().orEmpty())
            } else {
                val buf = ByteArray(256)
                val read = connectedSocket.getInputStream().read(buf)
                if (read > 0) {
                    sanitizeBanner(String(buf, 0, read, Charsets.ISO_8859_1))
                } else ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun inspectTlsCertificate(ip: String, port: Int, timeoutMs: Int): TlsCertInfo? {
        return try {
            val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            })
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, trustAll, null)
            val rawSocket = Socket()
            rawSocket.soTimeout = timeoutMs
            rawSocket.connect(InetSocketAddress(ip, port), timeoutMs)
            (sslContext.socketFactory.createSocket(rawSocket, ip, port, true) as SSLSocket).use { ssl ->
                ssl.soTimeout = timeoutMs
                ssl.startHandshake()
                val session = ssl.session
                val cert = session.peerCertificates.firstOrNull() as? X509Certificate ?: return null
                val subjectDn = cert.subjectX500Principal.name
                val issuerDn = cert.issuerX500Principal.name
                val expiresMs = cert.notAfter.time
                val nowMs = System.currentTimeMillis()
                val daysRemaining = TimeUnit.MILLISECONDS.toDays(expiresMs - nowMs)
                TlsCertInfo(
                    subjectCn = extractCn(subjectDn),
                    issuerCn = extractCn(issuerDn),
                    protocol = session.protocol,
                    cipherSuite = session.cipherSuite.replace("TLS_", ""),
                    expiresAtEpochMs = expiresMs,
                    daysRemaining = daysRemaining,
                    isExpired = expiresMs < nowMs,
                    isSelfSigned = subjectDn == issuerDn
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractCn(dn: String): String {
        val cnPart = dn.split(",").map { it.trim() }.firstOrNull { it.startsWith("CN=", ignoreCase = true) }
        return cnPart?.substringAfter("=") ?: dn.take(40)
    }

    private fun sanitizeBanner(raw: String): String {
        return raw.replace(Regex("[\\p{Cntrl}&&[^\t ]]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(140)
    }

    fun formatNmapReport(
        targetInput: String,
        resolvedIp: String,
        hostname: String,
        profileName: String,
        durationMs: Long,
        totalPorts: Int,
        securityScore: Int,
        timestampMs: Long,
        results: List<PortScanResult>
    ): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(timestampMs))
        val sb = StringBuilder()
        sb.appendLine("NetPulse Security Scan Report")
        sb.appendLine("Started: $dateStr")
        sb.appendLine("Profile: $profileName ($totalPorts TCP ports)")
        sb.appendLine("Target:  $targetInput ($resolvedIp)")
        if (hostname.isNotBlank() && hostname != resolvedIp) {
            sb.appendLine("Host:    $hostname")
        }
        sb.appendLine("Score:   $securityScore / 100")
        sb.appendLine()
        val openList = results.filter { it.state == PortState.OPEN }.sortedBy { it.port }
        val filteredCount = results.count { it.state == PortState.FILTERED }
        if (openList.isEmpty()) {
            sb.appendLine("No open TCP ports detected in scanned range.")
        } else {
            sb.appendLine("PORT       STATE   RISK      SERVICE          LATENCY  BANNER")
            openList.forEach { p ->
                val portCol = "${p.port}/tcp".padEnd(10)
                val stateCol = p.state.label.padEnd(7)
                val riskCol = p.risk.label.padEnd(9)
                val svcCol = p.service.take(15).padEnd(16)
                val latCol = "${p.latencyMs}ms".padEnd(8)
                sb.appendLine("$portCol $stateCol $riskCol $svcCol $latCol ${p.banner}")
            }
        }
        sb.appendLine()
        sb.appendLine("Summary: ${openList.size} open, $filteredCount filtered, ${(totalPorts - openList.size - filteredCount).coerceAtLeast(0)} closed")
        sb.appendLine("Elapsed: ${String.format(Locale.US, "%.2f", durationMs / 1000.0)} seconds")
        return sb.toString()
    }
}
