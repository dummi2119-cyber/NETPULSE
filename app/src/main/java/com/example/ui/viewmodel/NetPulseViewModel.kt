package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CustomProfileEntity
import com.example.data.local.NetPulseDatabase
import com.example.data.local.ScanRepository
import com.example.data.local.ScanSessionWithResults
import com.example.data.local.ScannerPreferences
import com.example.data.local.WatchlistHostEntity
import com.example.data.model.DiscoveredHost
import com.example.data.model.DnsRecordItem
import com.example.data.model.DnsRecordType
import com.example.data.model.HttpAuditResult
import com.example.data.model.IpIntelResult
import com.example.data.model.LocalNetworkInfo
import com.example.data.model.LogSeverity
import com.example.data.model.PingSummary
import com.example.data.model.PortScanResult
import com.example.data.model.PortState
import com.example.data.model.RdapDomainResult
import com.example.data.model.ScanEvent
import com.example.data.model.ScanProfile
import com.example.data.model.ScannerSettings
import com.example.data.model.SubnetInfo
import com.example.data.model.TerminalLogLine
import com.example.data.model.WifiDiagnostics
import com.example.data.scanner.LanDiscoveryEvent
import com.example.data.scanner.LanDiscoveryScanner
import com.example.data.scanner.NetworkToolkit
import com.example.data.scanner.PortKnowledgeBase
import com.example.data.scanner.SmartDiscovery
import com.example.data.scanner.SubnetCalculator
import com.example.data.scanner.TcpPortScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class AppDestination(val label: String) {
    SCAN("Scan"),
    NETWORK("Network"),
    WATCH("Watch"),
    TOOLS("Tools"),
    HISTORY("History")
}

enum class ToolTab(val label: String) {
    DNS("DNS"),
    HEADERS("Headers"),
    PING("Latency"),
    SUBNET("Subnet"),
    INTEL("IP/RDAP")
}

data class PortScannerUiState(
    val targetInput: String = "",
    val selectedProfile: ScanProfile = ScanProfile.QUICK,
    val customPortSpec: String = "22,80,443,8080,8443",
    val isScanning: Boolean = false,
    val hasCompletedScan: Boolean = false,
    val resolvedIp: String = "",
    val hostname: String = "",
    val scannedCount: Int = 0,
    val totalPorts: Int = 0,
    val openCount: Int = 0,
    val filteredCount: Int = 0,
    val closedCount: Int = 0,
    val currentPort: Int = 0,
    val durationMs: Long = 0L,
    val securityScore: Int = 100,
    val openFindings: List<PortScanResult> = emptyList(),
    val filteredFindings: List<PortScanResult> = emptyList(),
    val terminalLogs: List<TerminalLogLine> = emptyList(),
    val errorMessage: String? = null,
    val showFiltered: Boolean = false
)

data class NetworkDiscoveryUiState(
    val networkInfo: LocalNetworkInfo = LocalNetworkInfo(),
    val wifiDiagnostics: WifiDiagnostics = WifiDiagnostics(),
    val isDiscovering: Boolean = false,
    val scannedCount: Int = 0,
    val totalHosts: Int = 254,
    val currentIp: String = "",
    val discoveredHosts: List<DiscoveredHost> = emptyList(),
    val lastDurationMs: Long = 0L,
    val errorMessage: String? = null
)

data class ToolsUiState(
    val activeTab: ToolTab = ToolTab.DNS,
    // DNS
    val dnsQuery: String = "",
    val dnsType: DnsRecordType = DnsRecordType.A,
    val dnsLoading: Boolean = false,
    val dnsRecords: List<DnsRecordItem> = emptyList(),
    val dnsError: String? = null,
    val dnsSearched: Boolean = false,
    // HTTP Headers
    val httpUrl: String = "",
    val httpLoading: Boolean = false,
    val httpAudit: HttpAuditResult? = null,
    val httpError: String? = null,
    // TCP Ping
    val pingTarget: String = "",
    val pingPort: String = "443",
    val pingRunning: Boolean = false,
    val pingSummary: PingSummary? = null,
    val pingError: String? = null,
    // Subnet Calculator
    val subnetInput: String = "192.168.1.0/24",
    val subnetInfo: SubnetInfo? = SubnetCalculator.calculate("192.168.1.0/24").getOrNull(),
    val subnetError: String? = null,
    // IP / RDAP Intel
    val intelQuery: String = "",
    val intelLoading: Boolean = false,
    val ipIntel: IpIntelResult? = null,
    val rdapInfo: RdapDomainResult? = null,
    val intelError: String? = null
)

class NetPulseViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NetPulseDatabase.getInstance(application)
    private val repository = ScanRepository(database.scanDao())
    private val watchlistDao = database.watchlistDao()
    private val prefs = ScannerPreferences(application)

    private val logIdCounter = AtomicLong(1L)
    private var scanJob: Job? = null
    private var discoveryJob: Job? = null
    private var pingJob: Job? = null

    private val _currentDestination = MutableStateFlow(AppDestination.SCAN)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _settings = MutableStateFlow(prefs.load())
    val settings: StateFlow<ScannerSettings> = _settings.asStateFlow()

    private val _scanState = MutableStateFlow(PortScannerUiState())
    val scanState: StateFlow<PortScannerUiState> = _scanState.asStateFlow()

    private val _networkState = MutableStateFlow(NetworkDiscoveryUiState())
    val networkState: StateFlow<NetworkDiscoveryUiState> = _networkState.asStateFlow()

    private val _toolsState = MutableStateFlow(ToolsUiState())
    val toolsState: StateFlow<ToolsUiState> = _toolsState.asStateFlow()

    val scanHistory: StateFlow<List<ScanSessionWithResults>> = repository.allScans
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val watchlistHosts: StateFlow<List<WatchlistHostEntity>> = watchlistDao.observeWatchlist()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val customProfiles: StateFlow<List<CustomProfileEntity>> = watchlistDao.observeProfiles()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isCheckingWatchlist = MutableStateFlow(false)
    val isCheckingWatchlist: StateFlow<Boolean> = _isCheckingWatchlist.asStateFlow()

    private val _selectedHistoryReport = MutableStateFlow<ScanSessionWithResults?>(null)
    val selectedHistoryReport: StateFlow<ScanSessionWithResults?> = _selectedHistoryReport.asStateFlow()

    private val _historySearch = MutableStateFlow("")
    val historySearch: StateFlow<String> = _historySearch.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    init {
        refreshNetworkInfo()
        val gw = _networkState.value.networkInfo.gatewayHint
        if (gw != "—" && gw.isNotBlank()) {
            _scanState.update { it.copy(targetInput = gw) }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _currentDestination.value = destination
        if (destination == AppDestination.NETWORK) {
            refreshNetworkInfo()
        }
    }

    fun openSettings() {
        _showSettings.value = true
    }

    fun closeSettings() {
        _showSettings.value = false
    }

    fun updateSettings(transform: (ScannerSettings) -> ScannerSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.save(updated)
    }

    // ---- Port Scanner Actions ----

    fun onTargetChanged(value: String) {
        _scanState.update { it.copy(targetInput = value, errorMessage = null) }
    }

    fun onProfileSelected(profile: ScanProfile) {
        _scanState.update { it.copy(selectedProfile = profile, errorMessage = null) }
    }

    fun onCustomPortsChanged(value: String) {
        _scanState.update { it.copy(customPortSpec = value, errorMessage = null) }
    }

    fun toggleShowFiltered(show: Boolean) {
        _scanState.update { it.copy(showFiltered = show) }
    }

    fun startScanFromHost(ip: String) {
        _scanState.update { it.copy(targetInput = ip, errorMessage = null) }
        _currentDestination.value = AppDestination.SCAN
        startPortScan()
    }

    fun startPortScan() {
        val state = _scanState.value
        val target = state.targetInput.trim()
        if (target.isBlank()) {
            _scanState.update { it.copy(errorMessage = "Enter a target IP address or hostname.") }
            return
        }

        val portsResult = if (state.selectedProfile == ScanProfile.CUSTOM) {
            PortKnowledgeBase.parsePortSpec(state.customPortSpec)
        } else {
            Result.success(state.selectedProfile.ports)
        }

        val ports = portsResult.getOrElse { err ->
            _scanState.update { it.copy(errorMessage = err.message ?: "Invalid port specification.") }
            return
        }

        scanJob?.cancel()
        _scanState.update {
            it.copy(
                isScanning = true,
                hasCompletedScan = false,
                resolvedIp = "",
                hostname = "",
                scannedCount = 0,
                totalPorts = ports.size,
                openCount = 0,
                filteredCount = 0,
                closedCount = 0,
                currentPort = 0,
                durationMs = 0L,
                securityScore = 100,
                openFindings = emptyList(),
                filteredFindings = emptyList(),
                terminalLogs = emptyList(),
                errorMessage = null
            )
        }

        val profileName = state.selectedProfile.title
        scanJob = viewModelScope.launch {
            TcpPortScanner.scan(target, ports, _settings.value).collect { event ->
                when (event) {
                    is ScanEvent.Resolved -> {
                        _scanState.update {
                            it.copy(resolvedIp = event.resolvedIp, hostname = event.hostname)
                        }
                    }
                    is ScanEvent.Log -> appendLog(event.message, event.severity)
                    is ScanEvent.Progress -> {
                        _scanState.update {
                            it.copy(
                                scannedCount = event.scannedCount,
                                totalPorts = event.totalCount,
                                openCount = event.openCount,
                                closedCount = event.closedCount,
                                filteredCount = event.filteredCount,
                                currentPort = event.currentPort
                            )
                        }
                    }
                    is ScanEvent.Finding -> {
                        _scanState.update { current ->
                            if (event.result.state == PortState.OPEN) {
                                val updated = (current.openFindings + event.result).sortedBy { it.port }
                                current.copy(
                                    openFindings = updated,
                                    securityScore = PortKnowledgeBase.calculateSecurityScore(updated)
                                )
                            } else {
                                current.copy(
                                    filteredFindings = (current.filteredFindings + event.result).sortedBy { it.port }
                                )
                            }
                        }
                    }
                    is ScanEvent.Finished -> {
                        _scanState.update {
                            it.copy(
                                isScanning = false,
                                hasCompletedScan = true,
                                resolvedIp = event.resolvedIp,
                                hostname = event.hostname,
                                durationMs = event.durationMs,
                                totalPorts = event.totalPorts,
                                openFindings = event.openResults,
                                filteredFindings = event.filteredResults,
                                openCount = event.openResults.size,
                                filteredCount = event.filteredResults.size,
                                closedCount = event.closedCount,
                                securityScore = event.securityScore
                            )
                        }
                        if (!event.cancelled) {
                            repository.saveScan(
                                targetInput = target,
                                resolvedIp = event.resolvedIp,
                                hostname = event.hostname,
                                profileName = profileName,
                                totalPorts = event.totalPorts,
                                openResults = event.openResults,
                                filteredResults = event.filteredResults,
                                closedCount = event.closedCount,
                                durationMs = event.durationMs,
                                securityScore = event.securityScore
                            )
                        }
                    }
                    is ScanEvent.Error -> {
                        appendLog("ERROR: ${event.message}", LogSeverity.ERROR)
                        _scanState.update {
                            it.copy(isScanning = false, errorMessage = event.message)
                        }
                    }
                }
            }
        }
    }

    fun stopPortScan() {
        scanJob?.cancel()
        scanJob = null
    }

    private fun appendLog(message: String, severity: LogSeverity) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val line = TerminalLogLine(
            id = logIdCounter.getAndIncrement(),
            timestamp = ts,
            message = message,
            severity = severity
        )
        _scanState.update { current ->
            val updated = (current.terminalLogs + line).takeLast(120)
            current.copy(terminalLogs = updated)
        }
    }

    // ---- LAN Discovery Actions ----

    fun refreshNetworkInfo() {
        val info = LanDiscoveryScanner.readLocalNetworkInfo(getApplication())
        val wifi = LanDiscoveryScanner.readWifiDiagnostics(getApplication())
        _networkState.update { current ->
            current.copy(
                networkInfo = info,
                wifiDiagnostics = wifi.copy(publicIp = current.wifiDiagnostics.publicIp)
            )
        }
        if (info.isConnected) {
            viewModelScope.launch {
                val pubIp = NetworkToolkit.fetchPublicIp()
                if (!pubIp.isNullOrBlank()) {
                    _networkState.update { current ->
                        current.copy(wifiDiagnostics = current.wifiDiagnostics.copy(publicIp = pubIp))
                    }
                }
            }
        }
    }

    fun startSubnetDiscovery() {
        refreshNetworkInfo()
        val info = _networkState.value.networkInfo
        discoveryJob?.cancel()
        _networkState.update {
            it.copy(
                isDiscovering = true,
                scannedCount = 0,
                totalHosts = 254,
                currentIp = "",
                discoveredHosts = emptyList(),
                errorMessage = null
            )
        }
        discoveryJob = viewModelScope.launch {
            LanDiscoveryScanner.discoverSubnet(getApplication(), info).collect { event ->
                when (event) {
                    is LanDiscoveryEvent.Started -> {
                        _networkState.update { it.copy(totalHosts = event.totalHosts) }
                    }
                    is LanDiscoveryEvent.Progress -> {
                        _networkState.update {
                            it.copy(
                                scannedCount = event.scanned,
                                totalHosts = event.total,
                                currentIp = event.currentIp
                            )
                        }
                    }
                    is LanDiscoveryEvent.HostFound -> {
                        _networkState.update { current ->
                            val merged = (current.discoveredHosts + event.host)
                                .distinctBy { it.ip }
                                .sortedWith(
                                    compareByDescending<DiscoveredHost> { it.isGateway }
                                        .thenByDescending { it.isSelf }
                                        .thenBy { ipSortKey(it.ip) }
                                )
                            current.copy(discoveredHosts = merged)
                        }
                    }
                    is LanDiscoveryEvent.Finished -> {
                        _networkState.update {
                            it.copy(isDiscovering = false, lastDurationMs = event.durationMs)
                        }
                    }
                    is LanDiscoveryEvent.Error -> {
                        _networkState.update {
                            it.copy(isDiscovering = false, errorMessage = event.message)
                        }
                    }
                }
            }
        }
    }

    fun stopSubnetDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        _networkState.update { it.copy(isDiscovering = false) }
    }

    private fun ipSortKey(ip: String): Int {
        val last = ip.substringAfterLast(".").toIntOrNull()
        return last ?: 999
    }

    // ---- Toolkit Actions ----

    fun selectToolTab(tab: ToolTab) {
        _toolsState.update { it.copy(activeTab = tab) }
    }

    fun onDnsQueryChanged(value: String) {
        _toolsState.update { it.copy(dnsQuery = value, dnsError = null) }
    }

    fun onDnsTypeSelected(type: DnsRecordType) {
        _toolsState.update { it.copy(dnsType = type, dnsError = null) }
        if (_toolsState.value.dnsQuery.isNotBlank()) {
            runDnsLookup()
        }
    }

    fun runDnsLookup() {
        val query = _toolsState.value.dnsQuery.trim()
        val type = _toolsState.value.dnsType
        if (query.isBlank()) {
            _toolsState.update { it.copy(dnsError = "Enter a domain or IP address.") }
            return
        }
        viewModelScope.launch {
            _toolsState.update { it.copy(dnsLoading = true, dnsError = null, dnsSearched = false) }
            val result = NetworkToolkit.lookupDns(query, type)
            result.onSuccess { records ->
                _toolsState.update {
                    it.copy(dnsLoading = false, dnsRecords = records, dnsSearched = true)
                }
            }.onFailure { err ->
                _toolsState.update {
                    it.copy(dnsLoading = false, dnsError = err.message ?: "Lookup failed", dnsSearched = true)
                }
            }
        }
    }

    fun onHttpUrlChanged(value: String) {
        _toolsState.update { it.copy(httpUrl = value, httpError = null) }
    }

    fun runHttpAudit() {
        val url = _toolsState.value.httpUrl.trim()
        if (url.isBlank()) {
            _toolsState.update { it.copy(httpError = "Enter a domain or URL to inspect.") }
            return
        }
        viewModelScope.launch {
            _toolsState.update { it.copy(httpLoading = true, httpError = null, httpAudit = null) }
            val result = NetworkToolkit.auditHttpHeaders(url)
            result.onSuccess { audit ->
                _toolsState.update { it.copy(httpLoading = false, httpAudit = audit) }
            }.onFailure { err ->
                _toolsState.update { it.copy(httpLoading = false, httpError = err.message ?: "Audit failed") }
            }
        }
    }

    fun onPingTargetChanged(value: String) {
        _toolsState.update { it.copy(pingTarget = value, pingError = null) }
    }

    fun onPingPortChanged(value: String) {
        if (value.all { it.isDigit() } && value.length <= 5) {
            _toolsState.update { it.copy(pingPort = value, pingError = null) }
        }
    }

    fun runTcpPing() {
        val target = _toolsState.value.pingTarget.trim()
        val port = _toolsState.value.pingPort.toIntOrNull()
        if (target.isBlank()) {
            _toolsState.update { it.copy(pingError = "Enter a host or IP address.") }
            return
        }
        if (port == null || port !in 1..65535) {
            _toolsState.update { it.copy(pingError = "Port must be between 1 and 65535.") }
            return
        }
        pingJob?.cancel()
        _toolsState.update { it.copy(pingRunning = true, pingError = null, pingSummary = null) }
        pingJob = viewModelScope.launch {
            val result = NetworkToolkit.runTcpPing(target, port, count = 8) { summary ->
                _toolsState.update { it.copy(pingSummary = summary) }
            }
            result.onFailure { err ->
                _toolsState.update { it.copy(pingRunning = false, pingError = err.message ?: "Probe failed") }
            }.onSuccess { finalSummary ->
                _toolsState.update { it.copy(pingRunning = false, pingSummary = finalSummary) }
            }
        }
    }

    fun stopTcpPing() {
        pingJob?.cancel()
        pingJob = null
        _toolsState.update { it.copy(pingRunning = false) }
    }

    // ---- History Actions ----

    fun onHistorySearchChanged(value: String) {
        _historySearch.value = value
    }

    fun selectHistoryReport(report: ScanSessionWithResults?) {
        _selectedHistoryReport.value = report
    }

    fun deleteHistoryReport(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteScan(sessionId)
            if (_selectedHistoryReport.value?.session?.id == sessionId) {
                _selectedHistoryReport.value = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
            _selectedHistoryReport.value = null
        }
    }

    // ---- Subnet & IP/RDAP Tools ----

    fun onSubnetInputChanged(value: String) {
        val res = SubnetCalculator.calculate(value)
        _toolsState.update {
            it.copy(
                subnetInput = value,
                subnetInfo = res.getOrNull() ?: it.subnetInfo,
                subnetError = if (value.isBlank()) null else res.exceptionOrNull()?.message
            )
        }
    }

    fun onIntelQueryChanged(value: String) {
        _toolsState.update { it.copy(intelQuery = value, intelError = null) }
    }

    fun runIntelLookup() {
        val q = _toolsState.value.intelQuery.trim()
        if (q.isBlank()) {
            _toolsState.update { it.copy(intelError = "Enter a public IP address or domain name.") }
            return
        }
        val looksLikeIp = q.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")) || q.contains(":")
        viewModelScope.launch {
            _toolsState.update {
                it.copy(intelLoading = true, intelError = null, ipIntel = null, rdapInfo = null)
            }
            val ipRes = NetworkToolkit.lookupIpIntel(q)
            val rdapRes = if (!looksLikeIp && q.contains(".")) {
                NetworkToolkit.lookupDomainRdap(q)
            } else {
                null
            }
            _toolsState.update {
                it.copy(
                    intelLoading = false,
                    ipIntel = ipRes.getOrNull(),
                    rdapInfo = rdapRes?.getOrNull(),
                    intelError = if (ipRes.isFailure && (rdapRes == null || rdapRes.isFailure)) {
                        ipRes.exceptionOrNull()?.message ?: "Lookup failed."
                    } else null
                )
            }
        }
    }

    fun lookupMyPublicIpIntel() {
        val pubIp = _networkState.value.wifiDiagnostics.publicIp
        if (pubIp != "—" && pubIp.isNotBlank()) {
            _toolsState.update { it.copy(intelQuery = pubIp) }
            runIntelLookup()
        } else {
            viewModelScope.launch {
                val fetched = NetworkToolkit.fetchPublicIp()
                if (!fetched.isNullOrBlank()) {
                    _networkState.update { it.copy(wifiDiagnostics = it.wifiDiagnostics.copy(publicIp = fetched)) }
                    _toolsState.update { it.copy(intelQuery = fetched) }
                    runIntelLookup()
                } else {
                    _toolsState.update { it.copy(intelError = "Unable to detect public IP.") }
                }
            }
        }
    }

    // ---- Watchlist, Custom Profiles & Wake-on-LAN ----

    fun addWatchlistHost(label: String, target: String, mac: String = "", baselinePorts: List<Int> = emptyList()) {
        val cleanTarget = TcpPortScanner.sanitizeTargetInput(target)
        if (cleanTarget.isBlank()) return
        val baselineCsv = baselinePorts.sorted().joinToString(",")
        viewModelScope.launch {
            watchlistDao.insertHost(
                WatchlistHostEntity(
                    label = label.ifBlank { cleanTarget },
                    target = cleanTarget,
                    macAddress = mac.trim(),
                    baselinePortsCsv = baselineCsv,
                    lastOpenPortsCsv = baselineCsv
                )
            )
        }
    }

    fun deleteWatchlistHost(id: Long) {
        viewModelScope.launch { watchlistDao.deleteHost(id) }
    }

    fun checkAllWatchlistHosts(onMessage: (String) -> Unit) {
        val list = watchlistHosts.value
        if (list.isEmpty()) return
        viewModelScope.launch {
            _isCheckingWatchlist.value = true
            var upCount = 0
            var alertCount = 0
            val quickPorts = listOf(21, 22, 23, 53, 80, 443, 445, 3306, 3389, 5432, 8080, 8443)
            coroutineScope {
                list.map { host ->
                    async(Dispatchers.IO) {
                        val t0 = System.nanoTime()
                        val resolvedIp = runCatching { InetAddress.getByName(host.target).hostAddress }.getOrNull()
                        val reachable = if (resolvedIp != null) {
                            val icmp = runCatching { InetAddress.getByName(resolvedIp).isReachable(450) }.getOrDefault(false)
                            val openPorts = quickPorts.filter { port ->
                                runCatching {
                                    Socket().use { s ->
                                        s.connect(InetSocketAddress(resolvedIp, port), 350)
                                        true
                                    }
                                }.getOrDefault(false)
                            }
                            val latency = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
                            val isUp = icmp || openPorts.isNotEmpty()
                            if (isUp) upCount++
                            val baselineSet = host.baselinePortsCsv.split(",")
                                .mapNotNull { it.trim().toIntOrNull() }
                                .toSet()
                            val newPorts = if (baselineSet.isNotEmpty()) {
                                openPorts.filter { it !in baselineSet }
                            } else emptyList()
                            if (newPorts.isNotEmpty()) alertCount++
                            val nextBaseline = if (baselineSet.isEmpty() && openPorts.isNotEmpty()) {
                                openPorts.sorted().joinToString(",")
                            } else host.baselinePortsCsv
                            watchlistDao.updateHost(
                                host.copy(
                                    lastStatus = if (isUp) "UP" else "DOWN",
                                    lastLatencyMs = if (isUp) latency else 0L,
                                    lastOpenPortsCsv = openPorts.sorted().joinToString(","),
                                    baselinePortsCsv = nextBaseline,
                                    newPortsAlertCsv = newPorts.sorted().joinToString(","),
                                    lastCheckedMs = System.currentTimeMillis()
                                )
                            )
                            isUp
                        } else {
                            watchlistDao.updateHost(
                                host.copy(
                                    lastStatus = "DOWN",
                                    lastLatencyMs = 0L,
                                    lastCheckedMs = System.currentTimeMillis()
                                )
                            )
                            false
                        }
                        reachable
                    }
                }.awaitAll()
            }
            _isCheckingWatchlist.value = false
            val summary = buildString {
                append("$upCount/${list.size} hosts online")
                if (alertCount > 0) append(" • $alertCount new port alert(s)!")
            }
            onMessage(summary)
        }
    }

    fun wakeHost(mac: String, onMessage: (String) -> Unit) {
        viewModelScope.launch {
            val info = _networkState.value.networkInfo
            val bcast = if (info.localIp.contains(".")) {
                val p = info.localIp.split(".")
                if (p.size == 4) "${p[0]}.${p[1]}.${p[2]}.255" else "255.255.255.255"
            } else "255.255.255.255"
            val res = SmartDiscovery.sendWakeOnLan(mac, bcast)
            onMessage(res.getOrElse { it.message ?: "Wake-on-LAN failed" })
        }
    }

    fun addCustomProfile(name: String, portsSpec: String, onMessage: (String) -> Unit) {
        val parsed = PortKnowledgeBase.parsePortSpec(portsSpec)
        if (parsed.isFailure) {
            onMessage(parsed.exceptionOrNull()?.message ?: "Invalid port range")
            return
        }
        viewModelScope.launch {
            watchlistDao.insertProfile(CustomProfileEntity(name = name, portsSpec = portsSpec))
            onMessage("Saved profile '$name'")
        }
    }

    fun deleteCustomProfile(id: Long) {
        viewModelScope.launch { watchlistDao.deleteProfile(id) }
    }

    fun applyCustomProfile(portsSpec: String) {
        _scanState.update {
            it.copy(
                selectedProfile = ScanProfile.CUSTOM,
                customPortSpec = portsSpec,
                errorMessage = null
            )
        }
        _currentDestination.value = AppDestination.SCAN
    }

    fun toggleProMode() {
        updateSettings { it.copy(proMode = !it.proMode) }
    }
}
