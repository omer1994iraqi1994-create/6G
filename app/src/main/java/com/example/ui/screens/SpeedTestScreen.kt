package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SpeedTestEntity
import com.example.data.model.SpeedTestLiveState
import com.example.data.model.SpeedTestPhase
import com.example.data.model.TelemetrySnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpeedHistoryBarChart
import com.example.ui.components.SpeedometerGauge
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryStatTile
import com.example.ui.components.ThroughputMiniChart
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraStrings
import com.example.ui.theme.NexoraAmber
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraEmeraldBright
import com.example.ui.theme.NexoraRose
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpeedTestScreen(
    snapshot: TelemetrySnapshot,
    liveState: SpeedTestLiveState,
    history: List<SpeedTestEntity>,
    onStartTest: () -> Unit,
    onStopTest: () -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalNexoraStrings.current
    val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    val isRunning = liveState.phase == SpeedTestPhase.PING ||
        liveState.phase == SpeedTestPhase.DOWNLOAD ||
        liveState.phase == SpeedTestPhase.UPLOAD

    val statusText = when (liveState.phase) {
        SpeedTestPhase.IDLE -> if (snapshot.isWifiConnected) "Wi-Fi Ready" else "${snapshot.operatorName} · ${snapshot.dataNetworkGen}"
        SpeedTestPhase.PING -> s.testingPing
        SpeedTestPhase.DOWNLOAD -> s.testingDownload
        SpeedTestPhase.UPLOAD -> s.testingUpload
        SpeedTestPhase.COMPLETE -> s.testCompleted
        SpeedTestPhase.ERROR -> s.testFailed
    }

    val gaugeAccent = when (liveState.phase) {
        SpeedTestPhase.UPLOAD -> NexoraEmeraldBright
        SpeedTestPhase.ERROR -> NexoraRose
        SpeedTestPhase.COMPLETE -> NexoraEmeraldBright
        else -> NexoraCyanGlow
    }

    val gaugeMbps = when (liveState.phase) {
        SpeedTestPhase.DOWNLOAD, SpeedTestPhase.UPLOAD -> liveState.currentMbps
        SpeedTestPhase.COMPLETE -> liveState.downloadMbps
        else -> 0f
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth()) {
                Text(s.speedTestTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Spacer(Modifier.height(2.dp))
                Text(s.speedTestSubtitle, style = MaterialTheme.typography.bodyMedium, color = NexoraTextSecondary)
            }
        }

        // Main Gauge & Action Button
        item {
            GlassCard(
                modifier = Modifier.widthIn(max = 700.dp),
                borderColor = gaugeAccent.copy(alpha = 0.55f),
                glowTint = gaugeAccent
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SpeedometerGauge(
                        mbps = gaugeMbps,
                        statusLabel = statusText,
                        accentColor = gaugeAccent
                    )

                    if (isRunning) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { liveState.progress.coerceIn(0f, 1f) },
                            color = gaugeAccent,
                            trackColor = Color(0xFF1A2A4A),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }

                    if (liveState.throughputSamples.size >= 2) {
                        Spacer(Modifier.height(10.dp))
                        ThroughputMiniChart(
                            samples = liveState.throughputSamples,
                            accentColor = gaugeAccent
                        )
                    }

                    if (liveState.phase == SpeedTestPhase.ERROR && !liveState.errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        StatusPill(
                            label = liveState.errorMessage,
                            color = NexoraRose
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = if (isRunning) onStopTest else onStartTest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) NexoraRose else NexoraElectricBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("speed_test_action_button")
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isRunning) s.stopTestBtn else s.startTestBtn,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Live 5 Metrics
        item {
            Column(
                modifier = Modifier.widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatTile(
                        title = s.downloadLabel,
                        value = if (liveState.downloadMbps > 0f) String.format("%.1f Mbps", liveState.downloadMbps) else "—",
                        icon = Icons.Filled.ArrowDownward,
                        accent = NexoraCyanGlow,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatTile(
                        title = s.uploadLabel,
                        value = if (liveState.uploadMbps > 0f) String.format("%.1f Mbps", liveState.uploadMbps) else "—",
                        icon = Icons.Filled.ArrowUpward,
                        accent = NexoraEmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatTile(
                        title = s.pingLabel,
                        value = if (liveState.pingMs > 0f) String.format("%.0f ms", liveState.pingMs) else "—",
                        icon = Icons.Filled.NetworkPing,
                        accent = NexoraAmber,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatTile(
                        title = s.jitterLabel,
                        value = if (liveState.jitterMs > 0f) String.format("%.1f ms", liveState.jitterMs) else "—",
                        icon = Icons.Filled.Timeline,
                        accent = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatTile(
                        title = s.stabilityScoreLabel,
                        value = if (liveState.stabilityPercent > 0) "${liveState.stabilityPercent}%" else "—",
                        icon = Icons.Filled.Verified,
                        accent = if (liveState.stabilityPercent >= 75) NexoraEmeraldBright else NexoraAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // History Chart + List
        item {
            SectionHeader(
                title = s.testHistoryTitle,
                modifier = Modifier.widthIn(max = 700.dp),
                trailing = {
                    if (history.isNotEmpty()) {
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("speed_clear_history_btn")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = NexoraTextSecondary, modifier = Modifier.size(16.dp))
                            Text(s.clearHistoryBtn, color = NexoraTextSecondary)
                        }
                    }
                }
            )
        }

        if (history.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.Speed,
                            contentDescription = null,
                            tint = NexoraCyanGlow.copy(alpha = 0.55f),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(s.noSpeedHistory, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(s.speedHistoryHint, style = MaterialTheme.typography.bodySmall, color = NexoraTextMuted)
                    }
                }
            }
        } else {
            item {
                GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatusPill(label = s.downloadLabel, color = NexoraCyanGlow)
                        StatusPill(label = s.uploadLabel, color = NexoraEmeraldBright)
                    }
                    Spacer(Modifier.height(6.dp))
                    SpeedHistoryBarChart(history = history)
                }
            }

            items(history, key = { it.id }) { item ->
                GlassCard(
                    modifier = Modifier.widthIn(max = 700.dp),
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${item.operatorName} · ${item.networkType}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = dateFmt.format(Date(item.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexoraTextMuted
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = String.format(
                                    "↓ %.1f Mbps   ↑ %.1f Mbps   •  %.0f ms  •  %d%%",
                                    item.downloadMbps,
                                    item.uploadMbps,
                                    item.pingMs,
                                    item.stabilityPercent
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = NexoraCyanGlow
                            )
                        }
                        IconButton(
                            onClick = { onDeleteItem(item.id) },
                            modifier = Modifier.testTag("speed_delete_${item.id}")
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete result",
                                tint = NexoraTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
