package com.example.data.model

enum class PortState(val label: String) {
    OPEN("OPEN"),
    CLOSED("CLOSED"),
    FILTERED("FILTERED")
}

enum class RiskLevel(val label: String, val penalty: Int) {
    LOW("LOW", 0),
    MEDIUM("MEDIUM", 8),
    HIGH("HIGH", 18),
    CRITICAL("CRITICAL", 30)
}

enum class ScanProfile(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String,
    val ports: List<Int>
) {
    QUICK(
        id = "quick",
        title = "Quick Scan",
        shortLabel = "Top 28",
        description = "Most common exposed services",
        ports = listOf(
            21, 22, 23, 25, 53, 80, 110, 111, 135, 139,
            143, 443, 445, 465, 587, 993, 995, 1433, 1521,
            2375, 3306, 3389, 5432, 5900, 6379, 8080, 8443, 27017
        )
    ),
    WEB(
        id = "web",
        title = "Web & API",
        shortLabel = "Web",
        description = "HTTP, HTTPS, proxies & dev servers",
        ports = listOf(
            80, 81, 443, 591, 2082, 2083, 3000, 3001, 4000,
            5000, 5173, 8000, 8008, 8080, 8081, 8443, 8888, 9000, 9090, 9200, 9443
        )
    ),
    INFRA(
        id = "infra",
        title = "DB & Infra",
        shortLabel = "Infra",
        description = "Databases, brokers, SSH, SMB & admin",
        ports = listOf(
            22, 23, 53, 139, 161, 389, 445, 636, 1433, 1521,
            2049, 2375, 2376, 3306, 3389, 4369, 5432, 5672,
            5900, 5985, 6379, 6443, 9042, 9200, 11211, 27017
        )
    ),
    COMMON_1024(
        id = "common_1024",
        title = "Well-Known",
        shortLabel = "1-1024",
        description = "Full privileged TCP port range",
        ports = (1..1024).toList()
    ),
    CUSTOM(
        id = "custom",
        title = "Custom",
        shortLabel = "Custom",
        description = "Specify ports or range (e.g. 22,80-90)",
        ports = emptyList()
    )
}

data class PortDefinition(
    val port: Int,
    val service: String,
    val description: String,
    val risk: RiskLevel,
    val recommendation: String
)

data class TlsCertInfo(
    val subjectCn: String,
    val issuerCn: String,
    val protocol: String,
    val cipherSuite: String,
    val expiresAtEpochMs: Long,
    val daysRemaining: Long,
    val isExpired: Boolean,
    val isSelfSigned: Boolean
)

data class PortScanResult(
    val port: Int,
    val state: PortState,
    val service: String,
    val latencyMs: Long,
    val banner: String = "",
    val risk: RiskLevel = RiskLevel.LOW,
    val description: String = "",
    val recommendation: String = "",
    val tlsInfo: TlsCertInfo? = null
)

enum class LogSeverity { INFO, SUCCESS, WARN, ERROR, PROMPT }

data class TerminalLogLine(
    val id: Long,
    val timestamp: String,
    val message: String,
    val severity: LogSeverity = LogSeverity.INFO
)

sealed interface ScanEvent {
    data class Resolved(val targetInput: String, val resolvedIp: String, val hostname: String) : ScanEvent
    data class Log(val message: String, val severity: LogSeverity = LogSeverity.INFO) : ScanEvent
    data class Progress(
        val scannedCount: Int,
        val totalCount: Int,
        val openCount: Int,
        val closedCount: Int,
        val filteredCount: Int,
        val currentPort: Int
    ) : ScanEvent
    data class Finding(val result: PortScanResult) : ScanEvent
    data class Finished(
        val resolvedIp: String,
        val hostname: String,
        val durationMs: Long,
        val totalPorts: Int,
        val openResults: List<PortScanResult>,
        val filteredResults: List<PortScanResult>,
        val closedCount: Int,
        val securityScore: Int,
        val cancelled: Boolean
    ) : ScanEvent
    data class Error(val message: String) : ScanEvent
}

data class LocalNetworkInfo(
    val interfaceName: String = "—",
    val localIp: String = "—",
    val prefixLength: Int = 24,
    val subnetCidr: String = "—",
    val gatewayHint: String = "—",
    val dnsServers: List<String> = emptyList(),
    val transportLabel: String = "Offline",
    val isConnected: Boolean = false
)

enum class DeviceRole(val label: String) {
    ROUTER("Gateway / Router"),
    WEB_SERVER("Web Service"),
    SSH_HOST("Linux / SSH"),
    FILE_SHARE("NAS / File Share"),
    CAST_MEDIA("Smart TV / Media"),
    PRINTER("Network Printer"),
    MOBILE_DEVICE("Mobile / IoT"),
    UNKNOWN("Active Host")
}

data class DiscoveredHost(
    val ip: String,
    val hostname: String,
    val latencyMs: Long,
    val openPorts: List<Int>,
    val role: DeviceRole,
    val isSelf: Boolean = false,
    val isGateway: Boolean = false,
    val discoverySource: String = "TCP"
)

enum class DnsRecordType(val label: String, val code: Int) {
    A("A", 1),
    AAAA("AAAA", 28),
    MX("MX", 15),
    TXT("TXT", 16),
    NS("NS", 2),
    CNAME("CNAME", 5),
    PTR("PTR", 12)
}

data class DnsRecordItem(
    val name: String,
    val type: String,
    val value: String,
    val ttl: Int? = null
)

data class HeaderCheckItem(
    val headerName: String,
    val statusLabel: String,
    val present: Boolean,
    val value: String,
    val guidance: String
)

data class HttpAuditResult(
    val requestedUrl: String,
    val finalUrl: String,
    val statusCode: Int,
    val statusMessage: String,
    val responseTimeMs: Long,
    val serverBanner: String,
    val tlsProtocol: String,
    val grade: String,
    val score: Int,
    val checks: List<HeaderCheckItem>,
    val rawHeaders: List<Pair<String, String>>
)

data class PingSample(
    val sequence: Int,
    val success: Boolean,
    val latencyMs: Long,
    val error: String = ""
)

data class PingSummary(
    val target: String,
    val resolvedIp: String,
    val port: Int,
    val samples: List<PingSample>,
    val sent: Int,
    val received: Int,
    val lossPercent: Int,
    val minMs: Long,
    val avgMs: Long,
    val maxMs: Long,
    val jitterMs: Long
)

data class ScannerSettings(
    val timeoutMs: Int = 700,
    val maxConcurrency: Int = 40,
    val grabBanners: Boolean = true,
    val inspectTls: Boolean = true,
    val darkMode: Boolean = true,
    val proMode: Boolean = false
)

data class WifiDiagnostics(
    val rssiDbm: Int? = null,
    val signalPercent: Int? = null,
    val linkSpeedMbps: Int? = null,
    val frequencyMhz: Int? = null,
    val bandLabel: String = "—",
    val qualityLabel: String = "—",
    val publicIp: String = "—"
)

data class SubnetInfo(
    val input: String,
    val networkAddress: String,
    val broadcastAddress: String,
    val subnetMask: String,
    val wildcardMask: String,
    val firstUsable: String,
    val lastUsable: String,
    val prefixLength: Int,
    val totalAddresses: Long,
    val usableHosts: Long,
    val ipClass: String,
    val scope: String
)

data class IpIntelResult(
    val query: String,
    val ip: String,
    val type: String,
    val country: String,
    val region: String,
    val city: String,
    val isp: String,
    val org: String,
    val asn: String,
    val timezone: String,
    val source: String
)

data class RdapEvent(
    val action: String,
    val date: String
)

data class RdapDomainResult(
    val domain: String,
    val handle: String,
    val registrar: String,
    val statuses: List<String>,
    val events: List<RdapEvent>,
    val nameservers: List<String>
)

data class ScanDiffResult(
    val previousTimestampMs: Long,
    val newlyOpenedPorts: List<Int>,
    val newlyClosedPorts: List<Int>,
    val scoreDelta: Int
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    TXT("TXT", "txt", "text/plain"),
    JSON("JSON", "json", "application/json"),
    CSV("CSV", "csv", "text/csv"),
    MARKDOWN("MD", "md", "text/markdown")
}

