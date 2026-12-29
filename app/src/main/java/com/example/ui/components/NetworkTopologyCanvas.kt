package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DiscoveredHost
import com.example.data.model.LocalNetworkInfo
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.RiskMediumColor
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TerminalBorder
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class TopologyNode(
    val id: String,
    val label: String,
    val subLabel: String,
    val position: Offset,
    val color: Color,
    val radiusPx: Float,
    val host: DiscoveredHost? = null
)

@Composable
fun InteractiveNetworkMap(
    networkInfo: LocalNetworkInfo,
    hosts: List<DiscoveredHost>,
    isScanning: Boolean,
    onScanHost: (String) -> Unit,
    onAddToWatchlist: (DiscoveredHost) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedHost by remember(hosts) {
        mutableStateOf<DiscoveredHost?>(hosts.firstOrNull { it.isGateway } ?: hosts.firstOrNull())
    }
    val riskyPorts = remember { setOf(21, 23, 445, 3389, 5900, 6379, 27017, 2375) }

    val infiniteTransition = rememberInfiniteTransition(label = "topoPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .clip(MaterialTheme.shapes.large)
                .background(TerminalBg)
                .border(1.dp, TerminalBorder, MaterialTheme.shapes.large)
        ) {
            var lastNodes by remember { mutableStateOf<List<TopologyNode>>(emptyList()) }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(lastNodes) {
                        detectTapGestures { tap ->
                            val tapped = lastNodes.firstOrNull { node ->
                                node.host != null && hypot(tap.x - node.position.x, tap.y - node.position.y) <= node.radiusPx + 24f
                            }
                            if (tapped?.host != null) {
                                selectedHost = tapped.host
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h * 0.56f)
                val internetPos = Offset(w / 2f, h * 0.14f)

                // Subtle radial backdrop glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmeraldPrimary.copy(alpha = 0.08f), Color.Transparent),
                        center = center,
                        radius = minOf(w, h) * 0.55f
                    ),
                    radius = minOf(w, h) * 0.55f,
                    center = center
                )

                // Orbit guide circle
                val orbitRadius = minOf(w, h) * 0.34f
                drawCircle(
                    color = TerminalBorder,
                    radius = orbitRadius,
                    center = center,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                )

                // Link from Internet to Gateway
                val gwOnline = networkInfo.isConnected
                drawLine(
                    color = if (gwOnline) CyanSecondary.copy(alpha = 0.65f) else Color(0xFF475569),
                    start = internetPos,
                    end = center,
                    strokeWidth = 2.dp.toPx()
                )
                if (gwOnline) {
                    val py = internetPos.y + (center.y - internetPos.y) * pulse
                    drawCircle(color = CyanSecondary, radius = 3.5.dp.toPx(), center = Offset(center.x, py))
                }

                val gwHost = hosts.firstOrNull { it.isGateway }
                val peers = hosts.filter { !it.isGateway }.take(10)

                val nodes = mutableListOf<TopologyNode>()
                nodes.add(
                    TopologyNode(
                        id = "internet",
                        label = "Internet",
                        subLabel = if (gwOnline) "WAN" else "Offline",
                        position = internetPos,
                        color = if (gwOnline) CyanSecondary else Color(0xFF64748B),
                        radiusPx = 18.dp.toPx()
                    )
                )
                nodes.add(
                    TopologyNode(
                        id = "gateway",
                        label = "Gateway",
                        subLabel = networkInfo.gatewayHint,
                        position = center,
                        color = if (gwHost != null && gwHost.openPorts.any { it in riskyPorts }) RiskMediumColor else EmeraldPrimary,
                        radiusPx = 24.dp.toPx(),
                        host = gwHost ?: DiscoveredHost(
                            ip = networkInfo.gatewayHint,
                            hostname = "Router / Gateway",
                            latencyMs = 0L,
                            openPorts = emptyList(),
                            role = com.example.data.model.DeviceRole.ROUTER,
                            isGateway = true
                        )
                    )
                )

                val count = peers.size.coerceAtLeast(1)
                peers.forEachIndexed { idx, host ->
                    val angle = Math.toRadians(30.0 + idx * (300.0 / count))
                    val x = center.x + (cos(angle) * orbitRadius * 1.15f).toFloat()
                    val y = center.y + (sin(angle) * orbitRadius * 0.85f).toFloat()
                    val pos = Offset(
                        x.coerceIn(30.dp.toPx(), w - 30.dp.toPx()),
                        y.coerceIn(36.dp.toPx(), h - 28.dp.toPx())
                    )
                    val color = when {
                        host.isSelf -> CyanSecondary
                        host.openPorts.any { it in riskyPorts } -> RiskMediumColor
                        else -> EmeraldPrimary
                    }

                    // Line connecting peer to gateway
                    drawLine(
                        color = color.copy(alpha = 0.42f),
                        start = center,
                        end = pos,
                        strokeWidth = 1.5.dp.toPx()
                    )
                    if (isScanning || host.ip == selectedHost?.ip) {
                        val px = center.x + (pos.x - center.x) * pulse
                        val py = center.y + (pos.y - center.y) * pulse
                        drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(px, py))
                    }

                    nodes.add(
                        TopologyNode(
                            id = host.ip,
                            label = if (host.isSelf) "You" else host.ip.substringAfterLast("."),
                            subLabel = host.ip,
                            position = pos,
                            color = color,
                            radiusPx = if (host.ip == selectedHost?.ip) 18.dp.toPx() else 14.dp.toPx(),
                            host = host
                        )
                    )
                }

                lastNodes = nodes

                // Draw node circles
                nodes.forEach { node ->
                    val isSelected = node.host != null && node.host.ip == selectedHost?.ip
                    if (isSelected) {
                        drawCircle(
                            color = node.color.copy(alpha = 0.25f),
                            radius = node.radiusPx + 8.dp.toPx(),
                            center = node.position
                        )
                    }
                    drawCircle(
                        color = Color(0xFF0E1621),
                        radius = node.radiusPx,
                        center = node.position
                    )
                    drawCircle(
                        color = node.color,
                        radius = node.radiusPx,
                        center = node.position,
                        style = Stroke(width = if (isSelected) 2.8.dp.toPx() else 1.8.dp.toPx())
                    )
                    drawCircle(
                        color = node.color,
                        radius = 4.dp.toPx(),
                        center = node.position
                    )
                }
            }

            // Legend overlay top-left
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegendDot("Safe", EmeraldPrimary)
                LegendDot("You / WAN", CyanSecondary)
                LegendDot("Review", RiskMediumColor)
            }

            Text(
                text = "Tap node to inspect",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            )

            Text(
                text = "${hosts.size} active node${if (hosts.size == 1) "" else "s"} • ${networkInfo.subnetCidr}",
                style = MonoSmall.copy(fontSize = 10.sp),
                color = Color(0xFF94A3B8),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        }

        // Selected Node Detail Strip
        selectedHost?.let { host ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = host.hostname,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${host.ip} • ${host.role.label} • ${host.discoverySource}",
                                style = MonoSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (host.latencyMs > 0) {
                            Text(
                                text = "${host.latencyMs}ms",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onScanHost(host.ip) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Ports")
                        }
                        OutlinedButton(
                            onClick = { onAddToWatchlist(host) },
                            modifier = Modifier.height(44.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Watch")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(modifier = Modifier.size(7.dp), shape = RoundedCornerShape(50), color = color) {}
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
    }
}
