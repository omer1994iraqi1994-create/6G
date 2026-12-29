package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AsiacellDiagnostic
import com.example.data.model.NetworkModeId
import com.example.data.model.TelemetrySnapshot
import com.example.data.model.VoiceProtectionStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraStrings
import com.example.ui.theme.NexoraAmber
import com.example.ui.theme.NexoraAsiacellAccent
import com.example.ui.theme.NexoraCardBorder
import com.example.ui.theme.NexoraCardNavy
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraEmeraldBright
import com.example.ui.theme.NexoraRose
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextSecondary

@Composable
fun NetworkControlScreen(
    snapshot: TelemetrySnapshot,
    selectedMode: NetworkModeId,
    previousMode: NetworkModeId,
    diagnostic: AsiacellDiagnostic,
    isModeSupported: (NetworkModeId) -> Boolean,
    onSelectMode: (NetworkModeId) -> Unit,
    onRestoreDefault: () -> Unit,
    onOpenRadioInfo: () -> Unit,
    onOpenMobileSettings: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onCopyRadioCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalNexoraStrings.current
    var pendingRiskyMode by remember { mutableStateOf<NetworkModeId?>(null) }

    pendingRiskyMode?.let { riskyMode ->
        AlertDialog(
            onDismissRequest = { pendingRiskyMode = null },
            containerColor = NexoraCardNavy,
            icon = {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = NexoraRose)
            },
            title = { Text(s.lteOnlyWarningTitle, color = Color.White) },
            text = {
                Text(s.lteOnlyWarningBody, color = NexoraTextSecondary)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSelectMode(riskyMode)
                        pendingRiskyMode = null
                    },
                    modifier = Modifier.testTag("confirm_risky_mode_btn")
                ) {
                    Text(s.applyProfileBtn, color = NexoraAmber, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRiskyMode = null }) {
                    Text(s.restoreDefaultBtn, color = NexoraEmeraldBright)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        item {
            Column(modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth()) {
                Text(
                    text = s.networkControlTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = s.networkControlSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NexoraTextSecondary
                )
            }
        }

        // Smart 4G + Incoming Call Protection Shield Card
        item {
            val shieldColor = when (snapshot.voiceProtection) {
                VoiceProtectionStatus.PROTECTED -> NexoraEmeraldBright
                VoiceProtectionStatus.AT_RISK -> NexoraRose
                VoiceProtectionStatus.UNKNOWN -> NexoraAmber
            }
            GlassCard(
                modifier = Modifier.widthIn(max = 700.dp),
                borderColor = shieldColor.copy(alpha = 0.65f),
                glowTint = shieldColor
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = shieldColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.smartCallProtectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = s.smartCallProtectionBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = NexoraTextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                KeyValueRow(
                    label = s.voiceServiceLabel,
                    value = "${snapshot.voiceNetworkType} · ${snapshot.voiceServiceStateLabel}",
                    valueColor = shieldColor
                )
                KeyValueRow(
                    label = s.dataServiceLabel,
                    value = snapshot.dataNetworkType,
                    valueColor = NexoraCyanGlow
                )
                KeyValueRow(
                    label = s.currentLiveMode,
                    value = if (s.isArabic) selectedMode.titleAr else selectedMode.titleEn,
                    valueColor = Color.White
                )
                if (snapshot.voiceProtection == VoiceProtectionStatus.AT_RISK || selectedMode == NetworkModeId.LTE_ONLY) {
                    Spacer(Modifier.height(6.dp))
                    StatusPill(
                        label = s.callStatusWarningBanner,
                        color = NexoraRose
                    )
                }
            }
        }

        // System Control Launchers (Official Non-Root OS Intents)
        item {
            GlassCard(
                modifier = Modifier.widthIn(max = 700.dp),
                borderColor = NexoraCyanGlow.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenRadioInfo,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexoraElectricBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_open_radio_info")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openRadioInfoBtn, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenMobileSettings,
                        border = BorderStroke(1.dp, NexoraCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_open_mobile_settings")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = NexoraCyanGlow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openMobileSettingsBtn, color = Color.White, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenInternetPanel,
                        border = BorderStroke(1.dp, NexoraCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_open_internet_panel")
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = NexoraCyanGlow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.openInternetPanelBtn, color = Color.White, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.dialerCodeNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = NexoraTextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onCopyRadioCode,
                        modifier = Modifier.testTag("btn_copy_radio_code")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = NexoraCyanGlow, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.copyCodeBtn, color = NexoraCyanGlow)
                    }
                }
            }
        }

        // Asiacell Advanced Support Card (adapts cleanly for global carriers)
        item {
            val accent = if (diagnostic.isAsiacell) NexoraAsiacellAccent else NexoraCyanGlow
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
                        Icon(Icons.Filled.CellTower, contentDescription = null, tint = accent)
                        Column {
                            Text(
                                text = if (diagnostic.isAsiacell) s.asiacellSupportTitle else s.globalCarrierDiagTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (diagnostic.isAsiacell) s.asiacellDiagSubtitle else diagnostic.carrierDisplay,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                    StatusPill(
                        label = "${diagnostic.healthScore}%",
                        color = when {
                            diagnostic.healthScore >= 80 -> NexoraEmeraldBright
                            diagnostic.healthScore >= 55 -> NexoraAmber
                            else -> NexoraRose
                        },
                        leadingDot = false
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (s.isArabic) diagnostic.summaryAr else diagnostic.summaryEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(Modifier.height(8.dp))
                val findings = if (s.isArabic) diagnostic.findingsAr else diagnostic.findingsEn
                findings.forEach { line ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("•", color = accent, fontWeight = FontWeight.Bold)
                        Text(line, style = MaterialTheme.typography.bodySmall, color = NexoraTextSecondary)
                    }
                }
            }
        }

        // All 9 Network Modes Section
        item {
            SectionHeader(
                title = s.targetProfile,
                modifier = Modifier.widthIn(max = 700.dp),
                trailing = {
                    TextButton(
                        onClick = onRestoreDefault,
                        modifier = Modifier.testTag("btn_restore_default_mode")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, tint = NexoraEmeraldBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.restoreDefaultBtn, color = NexoraEmeraldBright)
                    }
                }
            )
        }

        items(NetworkModeId.entries) { mode ->
            val supported = isModeSupported(mode)
            val isSelected = mode == selectedMode
            val isPrev = mode == previousMode && previousMode != selectedMode
            val border = when {
                isSelected -> NexoraCyanGlow
                !mode.callSafe -> NexoraRose.copy(alpha = 0.45f)
                else -> NexoraCardBorder
            }

            GlassCard(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .testTag("mode_card_${mode.name.lowercase()}"),
                borderColor = border,
                glowTint = if (isSelected) NexoraCyanGlow else null,
                onClick = if (supported) {
                    {
                        if (!mode.callSafe) pendingRiskyMode = mode
                        else onSelectMode(mode)
                    }
                } else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (s.isArabic) mode.titleAr else mode.titleEn,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (supported) Color.White else NexoraTextMuted
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = NexoraCyanGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (s.isArabic) mode.descAr else mode.descEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (supported) NexoraTextSecondary else NexoraTextMuted
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        label = if (supported) s.supportedLabel else s.restrictedLabel,
                        color = if (supported) NexoraEmeraldBright else NexoraTextMuted,
                        leadingDot = false
                    )
                    StatusPill(
                        label = if (mode.callSafe) s.callSafeLabel else s.callRiskWarning,
                        color = if (mode.callSafe) NexoraCyanGlow else NexoraRose,
                        leadingDot = false
                    )
                    if (mode.recommendedForAsiacell) {
                        StatusPill(
                            label = s.recommendedAction,
                            color = NexoraEmeraldBright,
                            leadingDot = false
                        )
                    } else if (isPrev) {
                        StatusPill(
                            label = if (s.isArabic) "السابق" else "Previous",
                            color = NexoraAmber,
                            leadingDot = false
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
