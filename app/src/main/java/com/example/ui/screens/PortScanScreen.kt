package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.CustomProfileEntity
import com.example.data.model.LocalNetworkInfo
import com.example.data.model.PortScanResult
import com.example.data.model.PortState
import com.example.data.model.ScanProfile
import com.example.data.scanner.PortKnowledgeBase
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import com.example.ui.components.MetricTile
import com.example.ui.components.RiskBadge
import com.example.ui.components.SecurityScoreGauge
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalConsolePanel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.RiskCriticalColor
import com.example.ui.theme.RiskLowColor
import com.example.ui.theme.RiskMediumColor
import com.example.ui.theme.StatusFilteredDark
import com.example.ui.theme.StatusOpenDark
import com.example.ui.viewmodel.PortScannerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PortScanScreen(
    state: PortScannerUiState,
    networkInfo: LocalNetworkInfo,
    proMode: Boolean,
    customProfiles: List<CustomProfileEntity>,
    onTargetChanged: (String) -> Unit,
    onProfileSelected: (ScanProfile) -> Unit,
    onCustomPortsChanged: (String) -> Unit,
    onApplyCustomProfile: (String) -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onToggleShowFiltered: (Boolean) -> Unit,
    onNavigateToNetwork: () -> Unit,
    onAddToWatchlist: (target: String, openPorts: List<Int>) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var outputTab by remember { mutableIntStateOf(0) } // 0 = Findings, 1 = Console
    val effectiveTab = if (!proMode && outputTab == 1) 0 else outputTab

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Radar Banner
            item {
                HeroScannerBanner(
                    networkInfo = networkInfo,
                    isScanning = state.isScanning,
                    onDiscoverClick = onNavigateToNetwork
                )
            }

            // Target Input & Profile Card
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
                            Text(
                                text = "Target Host",
                                style = MaterialTheme.typography.titleMedium
                            )
                            StatusPill(
                                label = if (state.isScanning) "SCANNING" else if (networkInfo.isConnected) networkInfo.transportLabel.uppercase() else "OFFLINE",
                                color = if (state.isScanning) MaterialTheme.colorScheme.secondary
                                else if (networkInfo.isConnected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                        }

                        OutlinedTextField(
                            value = state.targetInput,
                            onValueChange = onTargetChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("target_input"),
                            placeholder = {
                                Text(
                                    "192.168.1.1 or scanme.nmap.org",
                                    style = MonoMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            },
                            textStyle = MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Security,
                                    contentDescription = "Target host",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (state.targetInput.isNotEmpty()) {
                                    IconButton(onClick = { onTargetChanged("") }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Clear target"
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    focusManager.clearFocus()
                                    if (!state.isScanning) onStartScan()
                                }
                            ),
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        // Quick Target Shortcuts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (networkInfo.gatewayHint != "—") {
                                QuickTargetChip("Gateway", networkInfo.gatewayHint) {
                                    onTargetChanged(networkInfo.gatewayHint)
                                }
                            }
                            if (networkInfo.localIp != "—") {
                                QuickTargetChip("This Device", networkInfo.localIp) {
                                    onTargetChanged(networkInfo.localIp)
                                }
                            }
                            QuickTargetChip("Cloudflare DNS", "1.1.1.1") {
                                onTargetChanged("1.1.1.1")
                            }
                            QuickTargetChip("Google DNS", "8.8.8.8") {
                                onTargetChanged("8.8.8.8")
                            }
                        }

                        // Scan Profile Selector
                        Text(
                            text = "Scan Profile",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScanProfile.entries.forEach { profile ->
                                val selected = state.selectedProfile == profile
                                FilterChip(
                                    selected = selected,
                                    onClick = { onProfileSelected(profile) },
                                    label = {
                                        Text(
                                            text = profile.shortLabel,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    modifier = Modifier.testTag("profile_${profile.id}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                            customProfiles.forEach { custom ->
                                FilterChip(
                                    selected = state.selectedProfile == ScanProfile.CUSTOM && state.customPortSpec == custom.portsSpec,
                                    onClick = { onApplyCustomProfile(custom.portsSpec) },
                                    label = {
                                        Text(
                                            text = "★ ${custom.name}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                )
                            }
                        }
                        Text(
                            text = state.selectedProfile.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        AnimatedVisibility(visible = state.selectedProfile == ScanProfile.CUSTOM) {
                            OutlinedTextField(
                                value = state.customPortSpec,
                                onValueChange = onCustomPortsChanged,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_ports_input"),
                                label = { Text("Ports or Ranges") },
                                placeholder = { Text("22,80,443,8000-8080", style = MonoSmall) },
                                textStyle = MonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium
                            )
                        }

                        if (state.errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.WarningAmber,
                                        contentDescription = "Error",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = state.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        // Primary Action Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (state.isScanning) {
                                Button(
                                    onClick = onStopScan,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("stop_scan_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.action_stop_scan))
                                }
                            } else {
                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onStartScan()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("start_scan_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.action_start_scan))
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.notice_authorized_use),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // Progress Bar & Telemetry
            if (state.isScanning || state.hasCompletedScan || state.terminalLogs.isNotEmpty()) {
                item {
                    val progress = if (state.totalPorts > 0) {
                        (state.scannedCount.toFloat() / state.totalPorts.toFloat()).coerceIn(0f, 1f)
                    } else 0f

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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.resolvedIp.isNotBlank()) state.resolvedIp else state.targetInput,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            state.isScanning -> "Probing TCP port ${state.currentPort} • ${state.scannedCount}/${state.totalPorts}"
                                            state.hasCompletedScan -> "Completed in ${String.format(Locale.US, "%.2f", state.durationMs / 1000.0)}s • ${state.totalPorts} ports"
                                            else -> "Preparing probe..."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SecurityScoreGauge(score = state.securityScore, size = 68.dp)
                            }

                            LinearProgressIndicator(
                                progress = { if (state.hasCompletedScan && !state.isScanning) 1f else progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (state.isScanning) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricTile("Open", "${state.openCount}", StatusOpenDark, Modifier.weight(1f))
                                MetricTile("Filtered", "${state.filteredCount}", StatusFilteredDark, Modifier.weight(1f))
                                MetricTile("Closed", "${state.closedCount}", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                            }

                            // Simple Mode Plain-Language Health Verdict
                            val verdictColor = when {
                                state.securityScore >= 85 -> RiskLowColor
                                state.securityScore >= 60 -> RiskMediumColor
                                else -> RiskCriticalColor
                            }
                            val verdictTitle = when {
                                state.securityScore >= 85 -> "Looks Safe"
                                state.securityScore >= 60 -> "Review Recommended"
                                else -> "Action Needed"
                            }
                            val verdictDesc = when {
                                state.securityScore >= 85 -> "No high-risk exposed services found on this host."
                                state.securityScore >= 60 -> "Some services are open that should be verified or restricted."
                                else -> "High-risk ports are open. Tap any finding below for 3-step fixes."
                            }
                            Surface(
                                color = verdictColor.copy(alpha = 0.11f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, verdictColor.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            if (state.securityScore >= 85) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                            contentDescription = verdictTitle,
                                            tint = verdictColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(verdictTitle, style = MaterialTheme.typography.titleSmall, color = verdictColor)
                                            Text(verdictDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (state.hasCompletedScan) {
                                        IconButton(
                                            onClick = {
                                                onAddToWatchlist(
                                                    state.targetInput.ifBlank { state.resolvedIp },
                                                    state.openFindings.map { it.port }
                                                )
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.BookmarkAdd,
                                                contentDescription = "Add to Watchlist",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Segmented toggle: Findings vs Console (Console shown in Pro Mode)
                if (proMode) {
                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = effectiveTab == 0,
                                onClick = { outputTab = 0 },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                modifier = Modifier.testTag("tab_findings")
                            ) {
                                Text("Findings (${state.openFindings.size})")
                            }
                            SegmentedButton(
                                selected = effectiveTab == 1,
                                onClick = { outputTab = 1 },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                modifier = Modifier.testTag("tab_console")
                            ) {
                                Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Console")
                            }
                        }
                    }
                }

                if (effectiveTab == 1) {
                    item {
                        TerminalConsolePanel(logs = state.terminalLogs)
                    }
                } else {
                    if (state.openFindings.isEmpty() && state.hasCompletedScan) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Shield,
                                        contentDescription = "Protected",
                                        tint = RiskLowColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text(
                                            "No Open TCP Ports Found",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            "All scanned ports were closed or filtered by a firewall.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(state.openFindings, key = { "open_${it.port}" }) { finding ->
                        PortFindingCard(result = finding)
                    }

                    if (state.filteredFindings.isNotEmpty()) {
                        item {
                            OutlinedButton(
                                onClick = { onToggleShowFiltered(!state.showFiltered) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (state.showFiltered) "Hide Filtered Ports (${state.filteredFindings.size})"
                                    else "Show Filtered / Timed-Out Ports (${state.filteredFindings.size})"
                                )
                            }
                        }
                        if (state.showFiltered) {
                            items(state.filteredFindings.take(40), key = { "flt_${it.port}" }) { finding ->
                                PortFindingCard(result = finding)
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
private fun HeroScannerBanner(
    networkInfo: LocalNetworkInfo,
    isScanning: Boolean,
    onDiscoverClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(136.dp)
            .clip(MaterialTheme.shapes.large)
            .background(Color(0xFF090D12))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_radar_banner_1798021899521),
            contentDescription = "Network radar visualization",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xEC090D12),
                        0.58f to Color(0xBB090D12),
                        1f to Color(0x33090D12)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isScanning) "ACTIVE RECONNAISSANCE" else "SECURITY DIAGNOSTICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF10E88A)
                )
                Text(
                    text = "TCP Port Scanner",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFFE6EDF5)
                )
                Text(
                    text = if (networkInfo.isConnected) "LAN ${networkInfo.localIp} • ${networkInfo.subnetCidr}"
                    else "Ready for target resolution",
                    style = MonoSmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onDiscoverClick() }
                    .background(Color(0x3310E88A))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    Icons.Rounded.Lan,
                    contentDescription = null,
                    tint = Color(0xFF10E88A),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Sweep Local Network",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF10E88A)
                )
            }
        }
    }
}

@Composable
private fun QuickTargetChip(
    label: String,
    ip: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Rounded.Router,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = ip,
                    style = MonoSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun PortFindingCard(
    result: PortScanResult,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val stateColor = when (result.state) {
        PortState.OPEN -> StatusOpenDark
        PortState.FILTERED -> StatusFilteredDark
        PortState.CLOSED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = stateColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, stateColor.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${result.port}",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = stateColor
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${result.service}/tcp",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (result.tlsInfo != null) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "TLS certificate detected",
                                    tint = if (result.tlsInfo.isExpired || result.tlsInfo.isSelfSigned) RiskMediumColor else RiskLowColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = "${result.state.label} • ${result.latencyMs}ms",
                            style = MonoSmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (result.state == PortState.OPEN) {
                        RiskBadge(result.risk)
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (result.banner.isNotBlank() && !expanded) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = result.banner,
                    style = MonoSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (result.description.isNotBlank()) {
                        Text(
                            text = result.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (result.banner.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("SERVICE BANNER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(2.dp))
                                Text(result.banner, style = MonoSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                    result.tlsInfo?.let { tls ->
                        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(tls.expiresAtEpochMs))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (tls.isExpired) RiskCriticalColor.copy(alpha = 0.5f)
                                else if (tls.isSelfSigned) RiskMediumColor.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text("TLS CERTIFICATE • ${tls.protocol}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("Subject: ${tls.subjectCn}", style = MonoSmall)
                                Text("Issuer: ${tls.issuerCn}", style = MonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Cipher: ${tls.cipherSuite}", style = MonoSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = when {
                                        tls.isExpired -> "EXPIRED on $dateStr"
                                        tls.isSelfSigned -> "Self-signed • Expires $dateStr (${tls.daysRemaining}d)"
                                        else -> "Valid until $dateStr (${tls.daysRemaining}d remaining)"
                                    },
                                    style = MonoSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (tls.isExpired) RiskCriticalColor else if (tls.isSelfSigned) RiskMediumColor else RiskLowColor
                                )
                            }
                        }
                    }
                    if (result.state == PortState.OPEN) {
                        val plain = PortKnowledgeBase.plainSummary(result.port)
                        val steps = PortKnowledgeBase.remediationSteps(result.port)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "WHAT IT MEANS & HOW TO FIX",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = plain,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                steps.forEachIndexed { idx, step ->
                                    Text(
                                        text = "${idx + 1}. $step",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
