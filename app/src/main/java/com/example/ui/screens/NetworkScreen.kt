package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DeviceRole
import com.example.data.model.DiscoveredHost
import com.example.ui.components.InteractiveNetworkMap
import com.example.ui.components.RadarPulseView
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.viewmodel.NetworkDiscoveryUiState
import java.util.Locale
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun NetworkScreen(
    state: NetworkDiscoveryUiState,
    onRefreshInfo: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onScanHostPorts: (String) -> Unit,
    onAddToWatchlist: (DiscoveredHost) -> Unit
) {
    val info = state.networkInfo
    var viewTab by remember { mutableIntStateOf(0) } // 0 = Topology Map, 1 = List

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active Interface Card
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Wifi,
                                        contentDescription = "Active network",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(8.dp).size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = info.transportLabel,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Interface: ${info.interfaceName}",
                                        style = MonoSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = onRefreshInfo,
                                modifier = Modifier.testTag("refresh_network_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh network details")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfoBox("Local IP", info.localIp, Modifier.weight(1f))
                            InfoBox("Gateway", info.gatewayHint, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfoBox("Subnet", info.subnetCidr, Modifier.weight(1f))
                            InfoBox(
                                "DNS",
                                info.dnsServers.firstOrNull() ?: "—",
                                Modifier.weight(1f)
                            )
                        }
                        val wifi = state.wifiDiagnostics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfoBox(
                                "Public IP",
                                wifi.publicIp,
                                Modifier.weight(1f)
                            )
                            InfoBox(
                                "Wi-Fi Link",
                                when {
                                    wifi.linkSpeedMbps != null && wifi.bandLabel != "—" ->
                                        "${wifi.linkSpeedMbps} Mbps • ${wifi.bandLabel}"
                                    wifi.linkSpeedMbps != null -> "${wifi.linkSpeedMbps} Mbps"
                                    else -> wifi.bandLabel
                                },
                                Modifier.weight(1f)
                            )
                        }
                        if (wifi.rssiDbm != null && wifi.signalPercent != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SIGNAL STRENGTH (${wifi.qualityLabel.uppercase()})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${wifi.rssiDbm} dBm • ${wifi.signalPercent}%",
                                        style = MonoSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (wifi.signalPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (wifi.signalPercent >= 60) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            }
                        }
                    }
                }
            }

            // View Mode Toggle: Interactive Map vs Devices List
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = viewTab == 0,
                        onClick = { viewTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("network_map_tab")
                    ) {
                        Text("Topology Map")
                    }
                    SegmentedButton(
                        selected = viewTab == 1,
                        onClick = { viewTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("network_list_tab")
                    ) {
                        Text("Devices (${state.discoveredHosts.size})")
                    }
                }
            }

            // Discovery Control Strip
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (viewTab == 0) {
                            InteractiveNetworkMap(
                                networkInfo = info,
                                hosts = state.discoveredHosts,
                                isScanning = state.isDiscovering,
                                onScanHost = onScanHostPorts,
                                onAddToWatchlist = onAddToWatchlist
                            )
                        } else {
                            RadarPulseView(
                                isActive = state.isDiscovering,
                                discoveredCount = state.discoveredHosts.size,
                                size = 140.dp
                            )
                        }
                        Text(
                            text = when {
                                state.isDiscovering -> "Sweeping mDNS, SSDP & ${state.currentIp.ifBlank { info.subnetCidr }} (${state.scannedCount}/${state.totalHosts})"
                                state.discoveredHosts.isNotEmpty() -> "${state.discoveredHosts.size} active hosts found in ${String.format(Locale.US, "%.1f", state.lastDurationMs / 1000.0)}s"
                                else -> "Tap Discover to find devices via mDNS, SSDP & TCP"
                            },
                            style = MonoSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (state.isDiscovering) {
                            val prog = (state.scannedCount.toFloat() / state.totalHosts.coerceAtLeast(1)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { prog },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }

                        if (state.errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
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

                        if (state.isDiscovering) {
                            Button(
                                onClick = onStopDiscovery,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("stop_discovery_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Stop Sweep")
                            }
                        } else {
                            Button(
                                onClick = onStartDiscovery,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("discover_hosts_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.Radar, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_scan_subnet))
                            }
                        }
                    }
                }
            }

            if (state.discoveredHosts.isNotEmpty()) {
                item {
                    Text(
                        text = "Discovered Devices (${state.discoveredHosts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(state.discoveredHosts, key = { it.ip }) { host ->
                    DiscoveredHostCard(
                        host = host,
                        onScanPorts = { onScanHostPorts(host.ip) }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun InfoBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MonoMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DiscoveredHostCard(
    host: DiscoveredHost,
    onScanPorts: () -> Unit
) {
    val icon: ImageVector = when (host.role) {
        DeviceRole.ROUTER -> Icons.Rounded.Router
        DeviceRole.WEB_SERVER -> Icons.Rounded.Language
        DeviceRole.SSH_HOST -> Icons.Rounded.Terminal
        DeviceRole.FILE_SHARE -> Icons.Rounded.FolderShared
        DeviceRole.CAST_MEDIA -> Icons.Rounded.Tv
        DeviceRole.PRINTER -> Icons.Rounded.Print
        DeviceRole.MOBILE_DEVICE -> Icons.Rounded.Smartphone
        DeviceRole.UNKNOWN -> Icons.Rounded.Devices
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onScanPorts() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = if (host.isGateway) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = host.role.label,
                    tint = if (host.isGateway) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(10.dp).size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = host.ip,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (host.isGateway) {
                        StatusPill("GW", MaterialTheme.colorScheme.primary)
                    } else if (host.isSelf) {
                        StatusPill("YOU", MaterialTheme.colorScheme.secondary)
                    }
                }
                Text(
                    text = host.hostname,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (host.openPorts.isNotEmpty()) {
                    Text(
                        text = "Ports: ${host.openPorts.joinToString(", ")}",
                        style = MonoSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${host.latencyMs}ms",
                    style = MonoSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "SCAN →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
