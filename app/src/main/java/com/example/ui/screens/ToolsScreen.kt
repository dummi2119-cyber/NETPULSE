package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DnsRecordType
import com.example.data.model.SubnetInfo
import com.example.ui.components.LatencySparkline
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.RiskCriticalColor
import com.example.ui.theme.RiskLowColor
import com.example.ui.theme.RiskMediumColor
import com.example.ui.viewmodel.ToolTab
import com.example.ui.viewmodel.ToolsUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ToolsScreen(
    state: ToolsUiState,
    onSelectTab: (ToolTab) -> Unit,
    onDnsQueryChanged: (String) -> Unit,
    onDnsTypeSelected: (DnsRecordType) -> Unit,
    onRunDns: () -> Unit,
    onHttpUrlChanged: (String) -> Unit,
    onRunHttpAudit: () -> Unit,
    onPingTargetChanged: (String) -> Unit,
    onPingPortChanged: (String) -> Unit,
    onRunPing: () -> Unit,
    onStopPing: () -> Unit,
    onSubnetInputChanged: (String) -> Unit,
    onIntelQueryChanged: (String) -> Unit,
    onRunIntelLookup: () -> Unit,
    onLookupMyIp: () -> Unit
) {
    var showRawHeaders by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToolTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier.testTag("tool_tab_${tab.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            when (state.activeTab) {
                ToolTab.DNS -> {
                    item {
                        DnsToolCard(
                            state = state,
                            onQueryChanged = onDnsQueryChanged,
                            onTypeSelected = onDnsTypeSelected,
                            onLookup = onRunDns
                        )
                    }
                    if (state.dnsSearched && state.dnsRecords.isEmpty() && state.dnsError == null) {
                        item {
                            EmptyToolResult("No ${state.dnsType.label} records found for '${state.dnsQuery}'.")
                        }
                    }
                    items(state.dnsRecords.withIndex().toList(), key = { "${it.index}_${it.value.value}" }) { (_, rec) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(rec.type, MaterialTheme.colorScheme.secondary)
                                    if (rec.ttl != null) {
                                        Text(
                                            text = "TTL ${rec.ttl}s",
                                            style = MonoSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(rec.value, style = MonoMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(rec.name, style = MonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                ToolTab.HEADERS -> {
                    item {
                        HttpAuditCard(
                            state = state,
                            onUrlChanged = onHttpUrlChanged,
                            onAudit = onRunHttpAudit
                        )
                    }
                    state.httpAudit?.let { audit ->
                        item {
                            val gradeColor = when (audit.grade) {
                                "A+", "A" -> RiskLowColor
                                "B", "C" -> RiskMediumColor
                                else -> RiskCriticalColor
                            }
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        color = gradeColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, gradeColor)
                                    ) {
                                        Text(
                                            text = audit.grade,
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 26.sp,
                                            color = gradeColor
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${audit.statusCode} ${audit.statusMessage} • ${audit.responseTimeMs}ms",
                                            style = MonoMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "TLS: ${audit.tlsProtocol} • Score ${audit.score}/100",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Server: ${audit.serverBanner}",
                                            style = MonoSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        items(audit.checks, key = { it.headerName }) { check ->
                            val c = if (check.present) RiskLowColor else RiskCriticalColor
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                if (check.present) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                                contentDescription = check.statusLabel,
                                                tint = c,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = check.headerName,
                                                style = MonoMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        StatusPill(check.statusLabel, c)
                                    }
                                    Text(
                                        text = check.value,
                                        style = MonoSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = check.guidance,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        if (audit.rawHeaders.isNotEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showRawHeaders = !showRawHeaders },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Raw Response Headers (${audit.rawHeaders.size})",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Icon(
                                                if (showRawHeaders) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (showRawHeaders) "Hide raw headers" else "Show raw headers"
                                            )
                                        }
                                        AnimatedVisibility(visible = showRawHeaders) {
                                            Column(
                                                modifier = Modifier.padding(top = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                audit.rawHeaders.forEach { (name, value) ->
                                                    Column {
                                                        Text(name, style = MonoSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.secondary)
                                                        Text(value, style = MonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ToolTab.PING -> {
                    item {
                        TcpPingCard(
                            state = state,
                            onTargetChanged = onPingTargetChanged,
                            onPortChanged = onPingPortChanged,
                            onStart = onRunPing,
                            onStop = onStopPing
                        )
                    }
                    state.pingSummary?.let { summary ->
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${summary.resolvedIp}:${summary.port}", style = MonoMedium)
                                        StatusPill(
                                            label = "${summary.lossPercent}% LOSS",
                                            color = if (summary.lossPercent == 0) RiskLowColor else RiskCriticalColor
                                        )
                                    }
                                    LatencySparkline(samples = summary.samples)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MetricTile("Min", "${summary.minMs}ms", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                        MetricTile("Avg", "${summary.avgMs}ms", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                        MetricTile("Max", "${summary.maxMs}ms", RiskMediumColor, Modifier.weight(1f))
                                        MetricTile("Jitter", "${summary.jitterMs}ms", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                ToolTab.SUBNET -> {
                    item {
                        SubnetCalculatorCard(
                            input = state.subnetInput,
                            info = state.subnetInfo,
                            error = state.subnetError,
                            onInputChanged = onSubnetInputChanged
                        )
                    }
                }

                ToolTab.INTEL -> {
                    item {
                        IpRdapIntelCard(
                            state = state,
                            onQueryChanged = onIntelQueryChanged,
                            onLookup = onRunIntelLookup,
                            onLookupMyIp = onLookupMyIp
                        )
                    }
                    state.ipIntel?.let { intel ->
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(intel.ip, style = MonoMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp))
                                        StatusPill(intel.asn, MaterialTheme.colorScheme.primary)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    DetailLine("ISP", intel.isp)
                                    DetailLine("Organization", intel.org)
                                    DetailLine("Location", listOf(intel.city, intel.region, intel.country).filter { it != "—" && it.isNotBlank() }.joinToString(", ").ifBlank { "—" })
                                    DetailLine("Timezone", intel.timezone)
                                    DetailLine("IP Type", intel.type)
                                }
                            }
                        }
                    }
                    state.rdapInfo?.let { rdap ->
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("RDAP / WHOIS: ${rdap.domain}", style = MaterialTheme.typography.titleMedium)
                                        StatusPill("REGISTRY", MaterialTheme.colorScheme.secondary)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    DetailLine("Registrar", rdap.registrar)
                                    rdap.events.forEach { ev ->
                                        DetailLine(ev.action, ev.date)
                                    }
                                    if (rdap.nameservers.isNotEmpty()) {
                                        DetailLine("Nameservers", rdap.nameservers.joinToString("\n"))
                                    }
                                    if (rdap.statuses.isNotEmpty()) {
                                        DetailLine("Status", rdap.statuses.joinToString(", "))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SubnetCalculatorCard(
    input: String,
    info: SubnetInfo?,
    error: String?,
    onInputChanged: (String) -> Unit
) {
    val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("IPv4 Subnet / CIDR Calculator", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChanged,
                    modifier = Modifier.fillMaxWidth().testTag("subnet_input"),
                    placeholder = { Text("192.168.1.0/24", style = MonoMedium) },
                    textStyle = MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("192.168.1.0/24", "10.0.0.0/16", "172.16.0.0/20", "192.168.10.0/28").forEach { preset ->
                        FilterChip(
                            selected = input.trim() == preset,
                            onClick = { onInputChanged(preset) },
                            label = { Text(preset, style = MonoSmall) }
                        )
                    }
                }
                if (error != null) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (info != null) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(info.scope, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        StatusPill(info.ipClass, MaterialTheme.colorScheme.secondary)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DetailLine("Network Address", "${info.networkAddress}/${info.prefixLength}")
                    DetailLine("Broadcast Address", info.broadcastAddress)
                    DetailLine("Subnet Mask", info.subnetMask)
                    DetailLine("Wildcard Mask", info.wildcardMask)
                    DetailLine("First Usable Host", info.firstUsable)
                    DetailLine("Last Usable Host", info.lastUsable)
                    DetailLine("Usable Hosts", nf.format(info.usableHosts))
                    DetailLine("Total Addresses", nf.format(info.totalAddresses))
                }
            }
        }
    }
}

@Composable
private fun IpRdapIntelCard(
    state: ToolsUiState,
    onQueryChanged: (String) -> Unit,
    onLookup: () -> Unit,
    onLookupMyIp: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("IP ASN & Domain RDAP Lookup", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = state.intelQuery,
                onValueChange = onQueryChanged,
                modifier = Modifier.fillMaxWidth().testTag("intel_query_input"),
                placeholder = { Text("8.8.8.8 or example.com", style = MonoMedium) },
                textStyle = MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )
            if (state.intelError != null) {
                Text(state.intelError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onLookup,
                    enabled = !state.intelLoading,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("intel_lookup_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (state.intelLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Inspect")
                    }
                }
                OutlinedButton(
                    onClick = onLookupMyIp,
                    enabled = !state.intelLoading,
                    modifier = Modifier.height(48.dp).testTag("my_ip_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("My IP")
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MonoSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun DnsToolCard(
    state: ToolsUiState,
    onQueryChanged: (String) -> Unit,
    onTypeSelected: (DnsRecordType) -> Unit,
    onLookup: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("DNS Record Lookup (DoH)", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = state.dnsQuery,
                onValueChange = onQueryChanged,
                modifier = Modifier.fillMaxWidth().testTag("dns_query_input"),
                placeholder = { Text("example.com or 1.1.1.1", style = MonoMedium) },
                textStyle = MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DnsRecordType.entries.forEach { type ->
                    FilterChip(
                        selected = state.dnsType == type,
                        onClick = { onTypeSelected(type) },
                        label = { Text(type.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
            if (state.dnsError != null) {
                Text(state.dnsError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = onLookup,
                enabled = !state.dnsLoading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dns_lookup_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                if (state.dnsLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Query Records")
                }
            }
        }
    }
}

@Composable
private fun HttpAuditCard(
    state: ToolsUiState,
    onUrlChanged: (String) -> Unit,
    onAudit: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Http, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("HTTP Security Header Audit", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = state.httpUrl,
                onValueChange = onUrlChanged,
                modifier = Modifier.fillMaxWidth().testTag("http_url_input"),
                placeholder = { Text("https://example.com", style = MonoMedium) },
                textStyle = MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                shape = MaterialTheme.shapes.medium
            )
            if (state.httpError != null) {
                Text(state.httpError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = onAudit,
                enabled = !state.httpLoading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("http_audit_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                if (state.httpLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Inspect Headers")
                }
            }
        }
    }
}

@Composable
private fun TcpPingCard(
    state: ToolsUiState,
    onTargetChanged: (String) -> Unit,
    onPortChanged: (String) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("TCP Latency Probe", style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.pingTarget,
                    onValueChange = onTargetChanged,
                    modifier = Modifier.weight(1f).testTag("ping_target_input"),
                    label = { Text("Host / IP") },
                    placeholder = { Text("1.1.1.1", style = MonoMedium) },
                    textStyle = MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
                OutlinedTextField(
                    value = state.pingPort,
                    onValueChange = onPortChanged,
                    modifier = Modifier.width(104.dp).testTag("ping_port_input"),
                    label = { Text("Port") },
                    textStyle = MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = MaterialTheme.shapes.medium
                )
            }
            if (state.pingError != null) {
                Text(state.pingError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (state.pingRunning) {
                Button(
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Stop Probe")
                }
            } else {
                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ping_start_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Run 8 Probes")
                }
            }
        }
    }
}

@Composable
private fun EmptyToolResult(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = message,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
