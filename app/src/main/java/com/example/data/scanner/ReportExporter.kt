package com.example.data.scanner

import com.example.data.local.ScanSessionWithResults
import com.example.data.local.toDomain
import com.example.data.model.ExportFormat
import com.example.data.model.PortState
import com.example.data.model.ScanDiffResult
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    fun format(report: ScanSessionWithResults, format: ExportFormat): String {
        val s = report.session
        val domainResults = report.results.map { it.toDomain() }
        return when (format) {
            ExportFormat.TXT -> TcpPortScanner.formatNmapReport(
                targetInput = s.targetInput,
                resolvedIp = s.resolvedIp,
                hostname = s.hostname,
                profileName = s.profileName,
                durationMs = s.durationMs,
                totalPorts = s.totalPorts,
                securityScore = s.securityScore,
                timestampMs = s.timestampMs,
                results = domainResults
            )
            ExportFormat.JSON -> {
                val root = JSONObject().apply {
                    put("generator", "NetPulse Android")
                    put("target", s.targetInput)
                    put("resolvedIp", s.resolvedIp)
                    put("hostname", s.hostname)
                    put("profile", s.profileName)
                    put("timestampMs", s.timestampMs)
                    put("durationMs", s.durationMs)
                    put("totalPorts", s.totalPorts)
                    put("openCount", s.openCount)
                    put("filteredCount", s.filteredCount)
                    put("closedCount", s.closedCount)
                    put("securityScore", s.securityScore)
                    val arr = JSONArray()
                    domainResults.sortedBy { it.port }.forEach { r ->
                        arr.put(JSONObject().apply {
                            put("port", r.port)
                            put("state", r.state.label)
                            put("service", r.service)
                            put("risk", r.risk.label)
                            put("latencyMs", r.latencyMs)
                            put("banner", r.banner)
                            put("recommendation", r.recommendation)
                            r.tlsInfo?.let { tls ->
                                put("tls", JSONObject().apply {
                                    put("protocol", tls.protocol)
                                    put("subject", tls.subjectCn)
                                    put("issuer", tls.issuerCn)
                                    put("daysRemaining", tls.daysRemaining)
                                    put("expired", tls.isExpired)
                                    put("selfSigned", tls.isSelfSigned)
                                })
                            }
                        })
                    }
                    put("findings", arr)
                }
                root.toString(2)
            }
            ExportFormat.CSV -> {
                val sb = StringBuilder()
                sb.appendLine("port,state,service,risk,latency_ms,banner")
                domainResults.sortedBy { it.port }.forEach { r ->
                    val safeBanner = r.banner.replace("\"", "\"\"")
                    sb.appendLine("${r.port},${r.state.label},${r.service},${r.risk.label},${r.latencyMs},\"$safeBanner\"")
                }
                sb.toString()
            }
            ExportFormat.MARKDOWN -> {
                val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(s.timestampMs))
                val sb = StringBuilder()
                sb.appendLine("# NetPulse Scan Report: `${s.targetInput}`")
                sb.appendLine()
                sb.appendLine("- **Resolved IP:** `${s.resolvedIp}`")
                sb.appendLine("- **Profile:** ${s.profileName} (${s.totalPorts} ports)")
                sb.appendLine("- **Security Score:** **${s.securityScore}/100**")
                sb.appendLine("- **Timestamp:** $dateStr")
                sb.appendLine("- **Summary:** ${s.openCount} open · ${s.filteredCount} filtered · ${s.closedCount} closed")
                sb.appendLine()
                val open = domainResults.filter { it.state == PortState.OPEN }.sortedBy { it.port }
                if (open.isEmpty()) {
                    sb.appendLine("_No open TCP ports detected._")
                } else {
                    sb.appendLine("| Port | Service | Risk | Latency | Banner |")
                    sb.appendLine("|---:|---|---|---:|---|")
                    open.forEach { r ->
                        val b = r.banner.replace("|", "\\|").ifBlank { "—" }
                        sb.appendLine("| `${r.port}/tcp` | ${r.service} | **${r.risk.label}** | ${r.latencyMs}ms | $b |")
                    }
                }
                sb.toString()
            }
        }
    }

    fun suggestedFileName(report: ScanSessionWithResults, format: ExportFormat): String {
        val safeTarget = report.session.targetInput.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(report.session.timestampMs))
        return "netpulse_${safeTarget}_${stamp}.${format.extension}"
    }

    fun computeScanDiff(
        current: ScanSessionWithResults,
        allScans: List<ScanSessionWithResults>
    ): ScanDiffResult? {
        val previous = allScans
            .filter {
                it.session.id != current.session.id &&
                    it.session.timestampMs < current.session.timestampMs &&
                    (it.session.resolvedIp == current.session.resolvedIp ||
                        it.session.targetInput.equals(current.session.targetInput, ignoreCase = true))
            }
            .maxByOrNull { it.session.timestampMs }
            ?: return null

        val currentOpen = current.results.filter { it.state == PortState.OPEN.name }.map { it.port }.toSet()
        val prevOpen = previous.results.filter { it.state == PortState.OPEN.name }.map { it.port }.toSet()

        return ScanDiffResult(
            previousTimestampMs = previous.session.timestampMs,
            newlyOpenedPorts = (currentOpen - prevOpen).sorted(),
            newlyClosedPorts = (prevOpen - currentOpen).sorted(),
            scoreDelta = current.session.securityScore - previous.session.securityScore
        )
    }
}
