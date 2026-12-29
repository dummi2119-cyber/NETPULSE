package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ScannerSettings
import com.example.ui.theme.MonoMedium
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: ScannerSettings,
    onUpdateSettings: ((ScannerSettings) -> ScannerSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Scanner Configuration",
                style = MaterialTheme.typography.headlineMedium
            )

            // Timeout slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Socket Connect Timeout", style = MaterialTheme.typography.titleMedium)
                    Text("${settings.timeoutMs} ms", style = MonoMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = settings.timeoutMs.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 50f).roundToInt() * 50).coerceIn(250, 2500)
                        onUpdateSettings { it.copy(timeoutMs = snapped) }
                    },
                    valueRange = 250f..2500f,
                    modifier = Modifier.testTag("timeout_slider")
                )
                Text(
                    "Lower values finish faster on LAN; higher values reduce false timeouts over cellular/WAN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Concurrency slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Max Parallel Probes", style = MaterialTheme.typography.titleMedium)
                    Text("${settings.maxConcurrency}", style = MonoMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Slider(
                    value = settings.maxConcurrency.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(10, 100)
                        onUpdateSettings { it.copy(maxConcurrency = snapped) }
                    },
                    valueRange = 10f..100f,
                    modifier = Modifier.testTag("concurrency_slider")
                )
                Text(
                    "Controls how many TCP connections open simultaneously.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ToggleRow(
                title = "Service Banner Grabbing",
                subtitle = "Read HTTP Server headers and SSH/FTP/SMTP greetings on open ports.",
                checked = settings.grabBanners,
                onCheckedChange = { checked -> onUpdateSettings { it.copy(grabBanners = checked) } }
            )

            ToggleRow(
                title = "TLS Certificate Inspection",
                subtitle = "Inspect certificate issuer, expiry date, and self-signed status on HTTPS ports.",
                checked = settings.inspectTls,
                onCheckedChange = { checked -> onUpdateSettings { it.copy(inspectTls = checked) } }
            )

            ToggleRow(
                title = "Pro Mode (Console & Raw Data)",
                subtitle = "Show live Nmap-style console, raw banners, and cipher details. Turn off for Simple plain-English guidance.",
                checked = settings.proMode,
                onCheckedChange = { checked -> onUpdateSettings { it.copy(proMode = checked) } }
            )

            ToggleRow(
                title = "Obsidian Dark Theme",
                subtitle = "Use high-contrast dark tactical palette.",
                checked = settings.darkMode,
                onCheckedChange = { checked -> onUpdateSettings { it.copy(darkMode = checked) } }
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Authorized Use Policy", style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.notice_authorized_use),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Privacy & Data Safety", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "• Zero personal data collected, sold, or uploaded to external accounts.\n" +
                            "• Scan history is stored exclusively on this device (local Room DB).\n" +
                            "• Uses minimal install-time permissions: Internet, Network State, Wi-Fi State.\n" +
                            "• DNS (DoH) and IP/RDAP lookups query public services only when you tap Lookup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
