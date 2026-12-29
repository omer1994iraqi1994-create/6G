package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SpeedTestEntity
import com.example.data.model.SignalSample
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NexoraAmber
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraEmerald
import com.example.ui.theme.NexoraEmeraldBright
import com.example.ui.theme.NexoraRose
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextSecondary
import kotlin.math.max

@Composable
fun SignalArcGauge(
    dbm: Int?,
    networkGen: String,
    qualityText: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    // Map -125..-55 dBm -> 0f..1f
    val rawFraction = if (dbm == null) 0f else ((dbm + 125f) / 70f).coerceIn(0.04f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "signal_gauge"
    )

    Box(modifier = modifier.size(168.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Background track
            drawArc(
                color = Color(0xFF1A2A4A),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Outer subtle halo
            if (animatedFraction > 0.02f) {
                drawArc(
                    color = accentColor.copy(alpha = 0.22f),
                    startAngle = 140f,
                    sweepAngle = 260f * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke + 8.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active gradient sweep
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(NexoraElectricBlue, NexoraCyanGlow, accentColor)
                    ),
                    startAngle = 140f,
                    sweepAngle = 260f * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StatusPill(
                label = networkGen,
                color = accentColor,
                leadingDot = true
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = dbm?.toString() ?: "—",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (dbm != null) "dBm" else "N/A",
                style = MaterialTheme.typography.labelSmall,
                color = NexoraTextSecondary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = qualityText,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun LiveSignalWaveform(
    samples: List<SignalSample>,
    emptyLabel: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(175.dp)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (samples.size < 2) {
            Text(
                text = emptyLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = NexoraTextMuted
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("-55 dBm", style = MaterialTheme.typography.labelSmall, color = NexoraTextMuted)
                    Text("${samples.last().dbm} dBm", style = MaterialTheme.typography.labelSmall, color = NexoraCyanGlow)
                }
                Spacer(Modifier.height(4.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val w = size.width
                    val h = size.height
                    val minDbm = -125f
                    val maxDbm = -55f
                    val range = maxDbm - minDbm

                    // Horizontal grid lines
                    val gridSteps = 4
                    for (i in 0..gridSteps) {
                        val y = h * i / gridSteps
                        drawLine(
                            color = Color(0xFF1E3254),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val count = samples.size
                    val stepX = w / (count - 1).coerceAtLeast(1)

                    val linePath = Path()
                    val fillPath = Path()

                    samples.forEachIndexed { idx, sample ->
                        val norm = ((sample.dbm - minDbm) / range).coerceIn(0f, 1f)
                        val x = idx * stepX
                        val y = h - norm * h
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }

                    fillPath.lineTo(w, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                NexoraCyanGlow.copy(alpha = 0.34f),
                                NexoraElectricBlue.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )

                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(NexoraElectricBlue, NexoraCyanGlow, NexoraEmeraldBright)
                        ),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Highlight last live reading dot
                    val lastNorm = ((samples.last().dbm - minDbm) / range).coerceIn(0f, 1f)
                    val lastY = h - lastNorm * h
                    drawCircle(
                        color = NexoraEmeraldBright.copy(alpha = 0.32f),
                        radius = 8.dp.toPx(),
                        center = Offset(w, lastY)
                    )
                    drawCircle(
                        color = NexoraEmeraldBright,
                        radius = 4.dp.toPx(),
                        center = Offset(w, lastY)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("-125 dBm", style = MaterialTheme.typography.labelSmall, color = NexoraTextMuted)
                    Text("${samples.size} samples", style = MaterialTheme.typography.labelSmall, color = NexoraTextMuted)
                }
            }
        }
    }
}

@Composable
fun SpeedometerGauge(
    mbps: Float,
    statusLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    // Non-linear scale: 0..200 Mbps feels responsive for both 3G/4G and 5G
    val maxScale = when {
        mbps > 200f -> 500f
        mbps > 100f -> 250f
        else -> 120f
    }
    val fraction by animateFloatAsState(
        targetValue = (mbps / maxScale).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 180f),
        label = "speedometer"
    )

    Box(modifier = modifier.size(224.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2f + 8.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Base arc
            drawArc(
                color = Color(0xFF172744),
                startAngle = 145f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Glow halo
            if (fraction > 0.01f) {
                drawArc(
                    color = accentColor.copy(alpha = 0.25f),
                    startAngle = 145f,
                    sweepAngle = 250f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke + 10.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(NexoraElectricBlue, NexoraCyanGlow, NexoraEmeraldBright)
                    ),
                    startAngle = 145f,
                    sweepAngle = 250f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format("%.1f", mbps),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 44.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Mbps",
                style = MaterialTheme.typography.labelLarge,
                color = accentColor
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = NexoraTextSecondary
            )
        }
    }
}

@Composable
fun ThroughputMiniChart(
    samples: List<Float>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (samples.size < 2) return
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
    ) {
        val w = size.width
        val h = size.height
        val maxVal = max(samples.maxOrNull() ?: 1f, 1f) * 1.15f
        val stepX = w / (samples.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = h - (value / maxVal).coerceIn(0f, 1f) * h
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun SpeedHistoryBarChart(
    history: List<SpeedTestEntity>,
    modifier: Modifier = Modifier
) {
    val recent = history.take(8).reversed()
    if (recent.isEmpty()) return
    val maxSpeed = max(recent.maxOf { max(it.downloadMbps, it.uploadMbps) }, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
            .padding(vertical = 6.dp)
    ) {
        val groupWidth = size.width / recent.size
        val barWidth = (groupWidth * 0.28f).coerceAtLeast(4.dp.toPx())
        val gap = 3.dp.toPx()

        recent.forEachIndexed { idx, entry ->
            val cx = idx * groupWidth + groupWidth / 2f
            val dlH = ((entry.downloadMbps / maxSpeed) * size.height).coerceAtLeast(4.dp.toPx())
            val ulH = ((entry.uploadMbps / maxSpeed) * size.height).coerceAtLeast(4.dp.toPx())

            drawRoundRect(
                color = NexoraCyanGlow,
                topLeft = Offset(cx - barWidth - gap / 2f, size.height - dlH),
                size = Size(barWidth, dlH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = NexoraEmerald,
                topLeft = Offset(cx + gap / 2f, size.height - ulH),
                size = Size(barWidth, ulH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

fun signalAccentColor(dbm: Int?): Color = when {
    dbm == null -> NexoraTextMuted
    dbm >= -85 -> NexoraEmeraldBright
    dbm >= -95 -> NexoraCyanGlow
    dbm >= -105 -> NexoraAmber
    else -> NexoraRose
}
