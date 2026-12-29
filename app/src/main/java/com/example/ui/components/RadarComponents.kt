package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LogSeverity
import com.example.data.model.PingSample
import com.example.data.model.RiskLevel
import com.example.data.model.TerminalLogLine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.RiskCriticalColor
import com.example.ui.theme.RiskHighColor
import com.example.ui.theme.RiskInfoColor
import com.example.ui.theme.RiskLowColor
import com.example.ui.theme.RiskMediumColor
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalError
import com.example.ui.theme.TerminalPrompt
import com.example.ui.theme.TerminalSuccess
import com.example.ui.theme.TerminalText
import com.example.ui.theme.TerminalWarn
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadarPulseView(
    isActive: Boolean,
    discoveredCount: Int,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outlineVariant

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Concentric radar rings
            listOf(0.28f, 0.54f, 0.78f, 0.98f).forEach { fraction ->
                drawCircle(
                    color = if (isActive) primary.copy(alpha = 0.25f) else outline.copy(alpha = 0.65f),
                    radius = radius * fraction,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // Crosshair lines
            drawLine(
                color = outline.copy(alpha = 0.5f),
                start = Offset(center.x, center.y - radius * 0.98f),
                end = Offset(center.x, center.y + radius * 0.98f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = outline.copy(alpha = 0.5f),
                start = Offset(center.x - radius * 0.98f, center.y),
                end = Offset(center.x + radius * 0.98f, center.y),
                strokeWidth = 1.dp.toPx()
            )

            // Animated sweep wedge
            if (isActive) {
                rotate(degrees = sweepAngle, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.72f to Color.Transparent,
                            0.94f to primary.copy(alpha = 0.28f),
                            1.0f to primary.copy(alpha = 0.68f),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true,
                        topLeft = Offset(center.x - radius * 0.96f, center.y - radius * 0.96f),
                        size = Size(radius * 1.92f, radius * 1.92f)
                    )
                    drawLine(
                        color = primary,
                        start = center,
                        end = Offset(center.x + radius * 0.96f, center.y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Blip dots for discovered hosts
            val blipCount = discoveredCount.coerceAtMost(10)
            for (i in 0 until blipCount) {
                val angleRad = Math.toRadians((i * 47.0 + 25.0))
                val distFrac = 0.34f + ((i * 19) % 52) / 100f
                val bx = center.x + (cos(angleRad) * radius * distFrac).toFloat()
                val by = center.y + (sin(angleRad) * radius * distFrac).toFloat()
                drawCircle(
                    color = secondary.copy(alpha = 0.3f),
                    radius = 6.dp.toPx(),
                    center = Offset(bx, by)
                )
                drawCircle(
                    color = primary,
                    radius = 2.8.dp.toPx(),
                    center = Offset(bx, by)
                )
            }

            // Center beacon
            drawCircle(
                color = if (isActive) primary else secondary,
                radius = 4.5.dp.toPx(),
                center = center
            )
        }
    }
}

@Composable
fun SecurityScoreGauge(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f) * 260f,
        animationSpec = tween(durationMillis = 550),
        label = "scoreSweep"
    )
    val gaugeColor = when {
        score >= 85 -> RiskLowColor
        score >= 65 -> RiskInfoColor
        score >= 45 -> RiskMediumColor
        else -> RiskCriticalColor
    }
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 7.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = gaugeColor,
                startAngle = 140f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = gaugeColor
            )
            Text(
                text = "SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 8.sp
            )
        }
    }
}

@Composable
fun RiskBadge(risk: RiskLevel, modifier: Modifier = Modifier) {
    val color = riskColor(risk)
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = risk.label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

fun riskColor(risk: RiskLevel): Color = when (risk) {
    RiskLevel.LOW -> RiskLowColor
    RiskLevel.MEDIUM -> RiskMediumColor
    RiskLevel.HIGH -> RiskHighColor
    RiskLevel.CRITICAL -> RiskCriticalColor
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TerminalConsolePanel(
    logs: List<TerminalLogLine>,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp, max = 280.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(TerminalBg)
            .border(1.dp, TerminalBorder, MaterialTheme.shapes.medium)
            .padding(12.dp)
    ) {
        if (logs.isEmpty()) {
            Text(
                text = "$ awaiting target scan...",
                style = MonoSmall,
                color = TerminalPrompt.copy(alpha = 0.7f)
            )
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(logs, key = { it.id }) { line ->
                    val textColor = when (line.severity) {
                        LogSeverity.PROMPT -> TerminalPrompt
                        LogSeverity.SUCCESS -> TerminalSuccess
                        LogSeverity.WARN -> TerminalWarn
                        LogSeverity.ERROR -> TerminalError
                        LogSeverity.INFO -> TerminalText
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = line.timestamp,
                            style = MonoSmall.copy(fontSize = 10.sp),
                            color = TerminalText.copy(alpha = 0.45f)
                        )
                        Text(
                            text = line.message,
                            style = MonoSmall,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LatencySparkline(
    samples: List<PingSample>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.secondary
    val fillTop = lineColor.copy(alpha = 0.28f)
    val failColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(TerminalBg)
            .border(1.dp, TerminalBorder, MaterialTheme.shapes.medium)
            .padding(12.dp)
    ) {
        // Horizontal grid lines
        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
            val y = size.height * frac
            drawLine(
                color = gridColor.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        if (samples.isEmpty()) return@Canvas

        val maxVal = (samples.filter { it.success }.maxOfOrNull { it.latencyMs } ?: 50L)
            .coerceAtLeast(10L) * 1.2f
        val stepX = if (samples.size > 1) size.width / (samples.size - 1).coerceAtLeast(1) else size.width

        val linePath = Path()
        val fillPath = Path()
        var started = false

        samples.forEachIndexed { idx, sample ->
            val x = if (samples.size == 1) size.width / 2f else idx * stepX
            if (sample.success) {
                val y = size.height - ((sample.latencyMs / maxVal) * size.height).coerceIn(4f, size.height)
                if (!started) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                    started = true
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
            } else {
                drawCircle(color = failColor, radius = 4.dp.toPx(), center = Offset(x, size.height - 6.dp.toPx()))
            }
        }

        if (started && samples.count { it.success } > 1) {
            val lastOkIdx = samples.indexOfLast { it.success }
            val lastX = if (samples.size == 1) size.width / 2f else lastOkIdx * stepX
            fillPath.lineTo(lastX, size.height)
            fillPath.close()
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent))
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
