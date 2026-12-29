package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomProfileEntity
import com.example.data.local.WatchlistHostEntity
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.RiskCriticalColor
import com.example.ui.theme.RiskLowColor
import com.example.ui.theme.RiskMediumColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WatchlistScreen(
    hosts: List<WatchlistHostEntity>,
    customProfiles: List<CustomProfileEntity>,
    isChecking: Boolean,
    onCheckAll: () -> Unit,
    onAddHost: (label: String, target: String, mac: String) -> Unit,
    onDeleteHost: (Long) -> Unit,
    onScanHost: (String) -> Unit,
    onWakeHost: (String) -> Unit,
    onAddProfile: (name: String, portsSpec: String) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onApplyProfile: (String) -> Unit
) {
    var showAddHostDialog by remember { mutableStateOf(false) }
    var showAddProfileDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Action Bar
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Host Watchlist", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Monitor routers, servers, and alert on new open ports.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill("${hosts.size} SAVED", MaterialTheme.colorScheme.secondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onCheckAll,
                                enabled = !isChecking && hosts.isNotEmpty(),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("check_watchlist_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                if (isChecking) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Check All")
                                }
                            }
                            OutlinedButton(
                                onClick = { showAddHostDialog = true },
                                modifier = Modifier.height(48.dp).testTag("add_watch_host_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Host")
                            }
                        }
                    }
                }
            }

            if (hosts.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text("No watched hosts yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Add your router, NAS, or website here to check uptime, detect new open ports, or send Wake-on-LAN.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(hosts, key = { "watch_${it.id}" }) { host ->
                    WatchlistHostCard(
                        host = host,
                        onScan = { onScanHost(host.target) },
                        onWake = { onWakeHost(host.macAddress) },
                        onDelete = { onDeleteHost(host.id) }
                    )
                }
            }

            // Custom Port Profiles Section
            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text("Custom Port Profiles", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(
                        onClick = { showAddProfileDialog = true },
                        modifier = Modifier.testTag("add_profile_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Profile")
                    }
                }
            }

            if (customProfiles.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "Save reusable port lists like \"Home Lab\" (22,80,443,3000,8080) or \"CCTV\" (80,554,8000) for 1-tap scanning.",
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(customProfiles, key = { "prof_${it.id}" }) { prof ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prof.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    prof.portsSpec,
                                    style = MonoSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onApplyProfile(prof.portsSpec) }) {
                                    Text("Use")
                                }
                                IconButton(onClick = { onDeleteProfile(prof.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete profile", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddHostDialog) {
        AddWatchHostDialog(
            onDismiss = { showAddHostDialog = false },
            onSave = { label, target, mac ->
                onAddHost(label, target, mac)
                showAddHostDialog = false
            }
        )
    }

    if (showAddProfileDialog) {
        AddProfileDialog(
            onDismiss = { showAddProfileDialog = false },
            onSave = { name, spec ->
                onAddProfile(name, spec)
                showAddProfileDialog = false
            }
        )
    }
}

@Composable
private fun WatchlistHostCard(
    host: WatchlistHostEntity,
    onScan: () -> Unit,
    onWake: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (host.lastStatus) {
        "UP" -> RiskLowColor
        "DOWN" -> RiskCriticalColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val hasNewPortAlert = host.newPortsAlertCsv.isNotBlank()
    val lastCheckedStr = if (host.lastCheckedMs > 0L) {
        SimpleDateFormat("HH:mm", Locale.US).format(Date(host.lastCheckedMs))
    } else "Never"

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (hasNewPortAlert) RiskMediumColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = host.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${host.target} • Checked $lastCheckedStr" +
                            if (host.lastLatencyMs > 0) " • ${host.lastLatencyMs}ms" else "",
                        style = MonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(host.lastStatus, statusColor)
            }

            if (hasNewPortAlert) {
                Surface(
                    color = RiskMediumColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RiskMediumColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = "New open ports vs baseline: ${host.newPortsAlertCsv}",
                            style = MonoSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = RiskMediumColor
                        )
                    }
                }
            } else if (host.lastOpenPortsCsv.isNotBlank()) {
                Text(
                    text = "Open: ${host.lastOpenPortsCsv}",
                    style = MonoSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onScan,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan")
                }
                if (host.macAddress.isNotBlank()) {
                    OutlinedButton(
                        onClick = onWake,
                        modifier = Modifier.height(42.dp),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Wake-on-LAN", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Wake")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Remove host", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AddWatchHostDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Host to Watchlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Friendly Name") },
                    placeholder = { Text("Home Router") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("IP or Domain") },
                    placeholder = { Text("192.168.1.1") },
                    textStyle = MonoMedium,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mac,
                    onValueChange = { mac = it },
                    label = { Text("MAC Address (optional for WoL)") },
                    placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                    textStyle = MonoSmall,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(label.ifBlank { target }, target.trim(), mac.trim()) },
                enabled = target.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddProfileDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var spec by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Port Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    placeholder = { Text("Home Lab") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = spec,
                    onValueChange = { spec = it },
                    label = { Text("Ports or Ranges") },
                    placeholder = { Text("22,80,443,3000,8080") },
                    textStyle = MonoMedium,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), spec.trim()) },
                enabled = name.isNotBlank() && spec.isNotBlank()
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
