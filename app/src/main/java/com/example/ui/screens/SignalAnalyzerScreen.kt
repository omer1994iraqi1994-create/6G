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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.EngineEventEntity
import com.example.data.model.EventSeverity
import com.example.data.model.SignalSample
import com.example.data.model.SmartEngineState
import com.example.data.model.TelemetrySnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LiveSignalWaveform
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryStatTile
import com.example.ui.components.signalAccentColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraStrings
import com.example.ui.theme.NexoraAmber
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraEmeraldBright
import com.example.ui.theme.NexoraRose
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

@Composable
fun SignalAnalyzerScreen(
    snapshot: TelemetrySnapshot,
    samples: List<SignalSample>,
    engineState: SmartEngineState,
    events: List<EngineEventEntity>,
    onRequestLocation: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalNexoraStrings.current
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val stats = remember(samples) {
        if (samples.isEmpty()) {
            Triple(null, null, null) to 0
        } else {
            val dbmList = samples.map { it.dbm }
            val minD = dbmList.minOrNull()
            val maxD = dbmList.maxOrNull()
            val avgD = dbmList.average().toInt()
            val variance = dbmList.map { (it - avgD) * (it - avgD) }.average()
            val std = sqrt(variance)
            val stability = (100 - (std * 5).toInt()).coerceIn(15, 100)
            Triple(minD, avgD, maxD) to stability
        }
    }
    val (minAvgMax, stabilityPct) = stats

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth()) {
                Text(s.analyzerTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Spacer(Modifier.height(2.dp))
                Text(s.analyzerSubtitle, style = MaterialTheme.typography.bodyMedium, color = NexoraTextSecondary)
            }
        }

        // Live Waveform Card
        item {
            val accent = signalAccentColor(snapshot.signalDbm)
            GlassCard(
                modifier = Modifier.widthIn(max = 700.dp),
                borderColor = accent.copy(alpha = 0.5f),
                glowTint = accent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = NexoraCyanGlow)
                        Text(s.liveWaveform, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    StatusPill(
                        label = snapshot.signalDbm?.let { "$it dBm" } ?: "—",
                        color = accent
                    )
                }
                Spacer(Modifier.height(10.dp))
                LiveSignalWaveform(
                    samples = samples,
                    emptyLabel = if (s.isArabic) "جاري جمع قراءات الإشارة الحقيقية…" else "Collecting real dBm samples…"
                )
            }
        }

        // Stats Row (MIN / AVG / MAX / STABILITY)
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
                        title = s.minLabel,
                        value = minAvgMax.first?.let { "$it dBm" } ?: "—",
                        icon = Icons.Filled.Timeline,
                        accent = NexoraAmber,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatTile(
                        title = s.avgLabel,
                        value = minAvgMax.second?.let { "$it dBm" } ?: "—",
                        icon = Icons.Filled.GraphicEq,
                        accent = NexoraCyanGlow,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatTile(
                        title = s.maxLabel,
                        value = minAvgMax.third?.let { "$it dBm" } ?: "—",
                        icon = Icons.Filled.Speed,
                        accent = NexoraEmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatTile(
                        title = s.stabilityLabel,
                        value = if (samples.isEmpty()) "—" else "$stabilityPct%",
                        subtitle = "${s.dropsDetected}: ${engineState.dropCount}",
                        icon = Icons.Filled.CellTower,
                        accent = if (stabilityPct >= 75) NexoraEmeraldBright else NexoraAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Serving Cell Tower Details Card
        item {
            GlassCard(
                modifier = Modifier.widthIn(max = 700.dp),
                borderColor = NexoraCyanGlow.copy(alpha = 0.38f)
            ) {
                SectionHeader(title = s.cellTowerInfo)
                Spacer(Modifier.height(8.dp))
                if (!snapshot.hasLocationPermission) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = NexoraAmber)
                        Text(
                            text = s.locationPermissionNeeded,
                            style = MaterialTheme.typography.bodySmall,
                            color = NexoraTextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onRequestLocation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexoraAmber,
                            contentColor = Color(0xFF1E1200)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("analyzer_grant_location_btn")
                    ) {
                        Text(s.grantLocationBtn, fontWeight = FontWeight.Bold)
                    }
                } else {
                    val c = snapshot.cellDetails
                    KeyValueRow(label = s.networkTypeLabel, value = c.type, valueColor = NexoraCyanGlow, monoValue = true)
                    KeyValueRow(label = s.bandLabel, value = c.band, valueColor = NexoraEmeraldBright, monoValue = true)
                    KeyValueRow(label = "Cell ID (CI / NCI)", value = c.cellId, monoValue = true)
                    KeyValueRow(label = "TAC / LAC", value = c.tacOrLac, monoValue = true)
                    KeyValueRow(label = "PCI / PSC", value = c.pci, monoValue = true)
                    KeyValueRow(label = "EARFCN / NRARFCN", value = c.arfcn, monoValue = true)
                    c.rsrpDbm?.let { KeyValueRow(label = "RSRP", value = "$it dBm", valueColor = signalAccentColor(it), monoValue = true) }
                    c.rsrqDb?.let { KeyValueRow(label = "RSRQ", value = "$it dB", monoValue = true) }
                    c.sinrDb?.let { KeyValueRow(label = "SINR / RSSNR", value = "$it dB", monoValue = true) }
                    c.cqi?.let { KeyValueRow(label = "CQI", value = "$it", monoValue = true) }
                    c.asu?.let { KeyValueRow(label = "ASU", value = "$it", monoValue = true) }
                }
            }
        }

        // Smart Engine Event Log (Room Persisted)
        item {
            SectionHeader(
                title = s.engineLogTitle,
                modifier = Modifier.widthIn(max = 700.dp),
                trailing = {
                    if (events.isNotEmpty()) {
                        TextButton(
                            onClick = onClearLogs,
                            modifier = Modifier.testTag("analyzer_clear_logs_btn")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = NexoraTextSecondary, modifier = Modifier.size(16.dp))
                            Text(s.clearLogBtn, color = NexoraTextSecondary)
                        }
                    }
                }
            )
        }

        if (events.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                    Text(s.noEventsYet, style = MaterialTheme.typography.bodyMedium, color = NexoraTextMuted)
                }
            }
        } else {
            items(events, key = { it.id }) { event ->
                val sev = runCatching { EventSeverity.valueOf(event.severity) }.getOrDefault(EventSeverity.INFO)
                val color = when (sev) {
                    EventSeverity.CRITICAL -> NexoraRose
                    EventSeverity.WARN -> NexoraAmber
                    EventSeverity.RECOVERY -> NexoraEmeraldBright
                    EventSeverity.INFO -> NexoraCyanGlow
                }
                GlassCard(
                    modifier = Modifier.widthIn(max = 700.dp),
                    borderColor = color.copy(alpha = 0.38f),
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (sev == EventSeverity.CRITICAL || sev == EventSeverity.WARN) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = if (s.isArabic) event.titleAr else event.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = color
                            )
                        }
                        Text(
                            text = timeFmt.format(Date(event.timestampMs)),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NexoraTextMuted
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (s.isArabic) event.detailAr else event.detailEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = NexoraTextSecondary
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
