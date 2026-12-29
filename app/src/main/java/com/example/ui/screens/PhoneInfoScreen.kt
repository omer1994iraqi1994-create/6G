package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.SignalQuality
import com.example.data.model.TelemetrySnapshot
import com.example.data.model.VolteStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.signalAccentColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraStrings
import com.example.ui.theme.NexoraAmber
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraEmeraldBright
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextSecondary

@Composable
fun PhoneInfoScreen(
    snapshot: TelemetrySnapshot,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalNexoraStrings.current
    var revealImei by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val qualityText = when (snapshot.signalQuality) {
        SignalQuality.EXCELLENT -> s.signalExcellent
        SignalQuality.GOOD -> s.signalGood
        SignalQuality.FAIR -> s.signalFair
        SignalQuality.WEAK -> s.signalWeak
        SignalQuality.NONE -> s.signalNone
    }

    val volteText = when (snapshot.volteStatus) {
        VolteStatus.ACTIVE -> s.volteActive
        VolteStatus.UNAVAILABLE -> s.volteUnavailable
        VolteStatus.RESTRICTED_BY_OS -> s.volteUnverified
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("phone_info_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Column {
                    Text(s.phoneInfoTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(s.phoneInfoSubtitle, style = MaterialTheme.typography.bodySmall, color = NexoraTextSecondary)
                }
            }
        }

        // IMEI Card (Always hidden by default!)
        item {
            GlassCard(
                modifier = Modifier.widthIn(max = 700.dp),
                borderColor = NexoraCyanGlow.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = NexoraCyanGlow, modifier = Modifier.size(18.dp))
                        Text("IMEI", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    TextButton(
                        onClick = { revealImei = !revealImei },
                        modifier = Modifier.testTag("phone_info_toggle_imei")
                    ) {
                        Icon(
                            if (revealImei) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = NexoraCyanGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (revealImei) " ${s.tapToHide}" else " ${s.tapToReveal}",
                            color = NexoraCyanGlow
                        )
                    }
                }
                val displayedImei = when {
                    !revealImei -> "•••• •••• •••• ••••"
                    !snapshot.imeiValue.isNullOrBlank() -> snapshot.imeiValue
                    else -> s.imeiRestrictedOs
                }
                Text(
                    text = displayedImei,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (revealImei && snapshot.imeiRestrictedByOs) NexoraAmber else Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.imeiHiddenHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = NexoraTextMuted
                )
            }
        }

        // SIM Information
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                SectionHeader(title = s.simInfoSection)
                Spacer(Modifier.height(6.dp))
                KeyValueRow(label = s.simStateLabel, value = snapshot.simStateLabel, valueColor = if (snapshot.isSimReady) NexoraEmeraldBright else NexoraAmber)
                KeyValueRow(label = s.simSlotLabel, value = "SIM ${snapshot.activeSlotIndex + 1} (${snapshot.availableSims.size.coerceAtLeast(1)})")
                KeyValueRow(label = s.operatorLabel, value = snapshot.operatorName, valueColor = NexoraCyanGlow)
                KeyValueRow(label = s.mccMncLabel, value = snapshot.mccMnc, monoValue = true)
                KeyValueRow(label = s.roamingLabel, value = if (snapshot.isRoaming) s.yesLabel else s.noLabel)
            }
        }

        // LTE / 5G NR Radio & Signal Details
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                SectionHeader(title = s.radioInfoSection)
                Spacer(Modifier.height(6.dp))
                KeyValueRow(label = s.dataTypeLabel, value = snapshot.dataNetworkType, valueColor = NexoraCyanGlow)
                KeyValueRow(label = s.voiceTypeLabel, value = snapshot.voiceNetworkType)
                KeyValueRow(
                    label = s.volteLabel,
                    value = volteText,
                    valueColor = if (snapshot.volteStatus == VolteStatus.ACTIVE) NexoraEmeraldBright else NexoraTextSecondary
                )
                KeyValueRow(
                    label = s.internetLabel,
                    value = if (snapshot.isInternetValidated) "${s.internetOnline} (${snapshot.activeTransport})" else s.internetOffline,
                    valueColor = if (snapshot.isInternetValidated) NexoraEmeraldBright else NexoraAmber
                )
                KeyValueRow(
                    label = "Signal Strength",
                    value = snapshot.signalDbm?.let { "$it dBm (Lv ${snapshot.signalLevel}/4)" } ?: s.unavailableLabel,
                    valueColor = signalAccentColor(snapshot.signalDbm),
                    monoValue = true
                )
                KeyValueRow(label = s.signalQualityLabel, value = qualityText, valueColor = signalAccentColor(snapshot.signalDbm))
                KeyValueRow(label = s.bandLabel, value = snapshot.cellDetails.band, monoValue = true)
                KeyValueRow(
                    label = s.nrSupportLabel,
                    value = if (snapshot.is5gSupported) s.yesLabel else s.noLabel,
                    valueColor = if (snapshot.is5gSupported) NexoraEmeraldBright else NexoraTextSecondary
                )
                KeyValueRow(label = s.lteSupportLabel, value = if (snapshot.isLteSupported) s.yesLabel else s.noLabel)
            }
        }

        // Device Hardware & Android OS
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                SectionHeader(title = s.deviceInfoSection)
                Spacer(Modifier.height(6.dp))
                KeyValueRow(label = s.deviceModelLabel, value = snapshot.deviceModel)
                KeyValueRow(label = s.androidVersionLabel, value = snapshot.androidVersion, monoValue = true)
                KeyValueRow(label = s.securityPatchLabel, value = snapshot.securityPatch, monoValue = true)
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
