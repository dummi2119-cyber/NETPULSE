package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ScanSessionWithResults
import com.example.data.local.toDomain
import com.example.data.model.ExportFormat
import com.example.data.model.PortState
import com.example.data.scanner.ReportExporter
import com.example.ui.components.MetricTile
import com.example.ui.components.SecurityScoreGauge
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.RiskCriticalColor
import com.example.ui.theme.RiskLowColor
import com.example.ui.theme.RiskMediumColor
import com.example.ui.theme.StatusFilteredDark
import com.example.ui.theme.StatusOpenDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    scans: List<ScanSessionWithResults>,
    searchQuery: String,
    selectedReport: ScanSessionWithResults?,
    onSearchChanged: (String) -> Unit,
    onSelectReport: (ScanSessionWithResults?) -> Unit,
    onDeleteReport: (Long) -> Unit,
    onClearAll: () -> Unit,
    onRescanTarget: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    if (selectedReport != null) {
        BackHandler { onSelectReport(null) }
        val diff = remember(selectedReport, scans) {
            ReportExporter.computeScanDiff(selectedReport, scans)
        }
        HistoryReportDetailScreen(
            report = selectedReport,
            diff = diff,
            onBack = { onSelectReport(null) },
            onDelete = { onDeleteReport(selectedReport.session.id) },
            onRescan = {
                val target = selectedReport.session.targetInput
                onSelectReport(null)
                onRescanTarget(target)
            },
            onShowMessage = onShowMessage
        )
        return
    }

    val filtered = if (searchQuery.isBlank()) scans else {
        scans.filter { item ->
            item.session.targetInput.contains(searchQuery, ignoreCase = true) ||
                item.session.resolvedIp.contains(searchQuery, ignoreCase = true) ||
                item.session.profileName.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (scans.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 420.dp)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_scans_1798021901688),
                    contentDescription = "No scan reports yet",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(180.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.empty_history_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.empty_history_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChanged,
                            modifier = Modifier.weight(1f).testTag("history_search_input"),
                            placeholder = { Text("Filter by host, IP or profile...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChanged("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.action_clear_history),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(filtered, key = { it.session.id }) { item ->
                    HistoryScanCard(
                        item = item,
                        onClick = { onSelectReport(item) },
                        onDelete = { onDeleteReport(item.session.id) }
                    )
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun HistoryScanCard(
    item: ScanSessionWithResults,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val s = item.session
    val dateStr = SimpleDateFormat("MMM d • HH:mm", Locale.US).format(Date(s.timestampMs))
    val scoreColor = when {
        s.securityScore >= 80 -> RiskLowColor
        s.securityScore >= 55 -> RiskMediumColor
        else -> RiskCriticalColor
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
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
                color = scoreColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${s.securityScore}",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = scoreColor
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = s.targetInput,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${s.resolvedIp} • ${s.profileName} • $dateStr",
                    style = MonoSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill("${s.openCount} OPEN", StatusOpenDark)
                    if (s.filteredCount > 0) {
                        StatusPill("${s.filteredCount} FLT", StatusFilteredDark)
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HistoryReportDetailScreen(
    report: ScanSessionWithResults,
    diff: com.example.data.model.ScanDiffResult?,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onRescan: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val session = report.session
    val domainResults = report.results.map { it.toDomain() }
    val openResults = domainResults.filter { it.state == PortState.OPEN }.sortedBy { it.port }
    var selectedFormat by remember { mutableStateOf(ExportFormat.TXT) }

    val formattedReport = remember(report, selectedFormat) {
        ReportExporter.format(report, selectedFormat)
    }

    // Zero-permission Storage Access Framework saver (Play Store compliant)
    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(selectedFormat.mimeType)
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(formattedReport.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Saved ${selectedFormat.label} report")
            } catch (e: Exception) {
                onShowMessage("Could not save file: ${e.localizedMessage}")
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Back to Reports")
                    }
                    Row {
                        IconButton(onClick = onRescan, modifier = Modifier.testTag("rescan_button")) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Re-scan target",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete report",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.targetInput,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = "${session.resolvedIp} • ${session.profileName}",
                                    style = MonoSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SecurityScoreGauge(score = session.securityScore, size = 70.dp)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricTile("Open", "${session.openCount}", StatusOpenDark, Modifier.weight(1f))
                            MetricTile("Filtered", "${session.filteredCount}", StatusFilteredDark, Modifier.weight(1f))
                            MetricTile("Closed", "${session.closedCount}", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                        }

                        // Export Format Picker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExportFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = selectedFormat == fmt,
                                    onClick = { selectedFormat = fmt },
                                    label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("export_fmt_${fmt.extension}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "NetPulse Report: ${session.targetInput}")
                                        putExtra(Intent.EXTRA_TEXT, formattedReport)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share ${selectedFormat.label} Report"))
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("share_report_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share")
                            }
                            OutlinedButton(
                                onClick = {
                                    saveDocumentLauncher.launch(ReportExporter.suggestedFileName(report, selectedFormat))
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("save_report_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save")
                            }
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("NetPulse Report", formattedReport))
                                    onShowMessage("${selectedFormat.label} report copied")
                                },
                                modifier = Modifier.height(48.dp).testTag("copy_report_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy report", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Scan Diff / Baseline Comparison Card
            if (diff != null) {
                item {
                    val prevDate = SimpleDateFormat("MMM d • HH:mm", Locale.US).format(Date(diff.previousTimestampMs))
                    val deltaColor = when {
                        diff.scoreDelta > 0 -> RiskLowColor
                        diff.scoreDelta < 0 -> RiskCriticalColor
                        else -> MaterialTheme.colorScheme.secondary
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = deltaColor, modifier = Modifier.size(18.dp))
                                    Text("Diff vs $prevDate", style = MaterialTheme.typography.titleSmall)
                                }
                                StatusPill(
                                    label = when {
                                        diff.scoreDelta > 0 -> "+${diff.scoreDelta} PTS"
                                        diff.scoreDelta < 0 -> "${diff.scoreDelta} PTS"
                                        else -> "NO CHANGE"
                                    },
                                    color = deltaColor
                                )
                            }
                            if (diff.newlyOpenedPorts.isEmpty() && diff.newlyClosedPorts.isEmpty()) {
                                Text(
                                    "Open port surface matches the previous scan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                if (diff.newlyOpenedPorts.isNotEmpty()) {
                                    Text(
                                        "+ Newly opened: ${diff.newlyOpenedPorts.joinToString(", ")}",
                                        style = MonoSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = RiskCriticalColor
                                    )
                                }
                                if (diff.newlyClosedPorts.isNotEmpty()) {
                                    Text(
                                        "- Closed since last scan: ${diff.newlyClosedPorts.joinToString(", ")}",
                                        style = MonoSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = RiskLowColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (openResults.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "No open TCP ports recorded during this scan.",
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(openResults, key = { "rep_${it.port}" }) { finding ->
                    PortFindingCard(result = finding)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
