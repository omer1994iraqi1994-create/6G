package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.data.model.TelemetrySnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraStrings
import com.example.ui.theme.NexoraAmber
import com.example.ui.theme.NexoraCardBorder
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraEmeraldBright
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextSecondary

@Composable
fun SettingsScreen(
    snapshot: TelemetrySnapshot,
    prefs: UserPreferences,
    onLanguageChange: (String) -> Unit,
    onSimSlotChange: (Int) -> Unit,
    onSmartEngineToggle: (Boolean) -> Unit,
    onCallProtectionToggle: (Boolean) -> Unit,
    onRefreshIntervalChange: (Int) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenPhoneInfo: () -> Unit,
    onTriggerRecovery: () -> Unit,
    onRestoreDefaultMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalNexoraStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth()) {
                Text(s.settingsTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Spacer(Modifier.height(2.dp))
                Text(s.settingsSubtitle, style = MaterialTheme.typography.bodyMedium, color = NexoraTextSecondary)
            }
        }

        // Language Toggle
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Language, contentDescription = null, tint = NexoraCyanGlow)
                    Text(s.languageSection, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = prefs.languageCode == "en",
                        onClick = { onLanguageChange("en") },
                        label = { Text("English") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NexoraElectricBlue,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("settings_lang_en")
                    )
                    FilterChip(
                        selected = prefs.languageCode == "ar",
                        onClick = { onLanguageChange("ar") },
                        label = { Text("العربية (RTL)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NexoraElectricBlue,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("settings_lang_ar")
                    )
                }
            }
        }

        // Dual-SIM Selector
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.SimCard, contentDescription = null, tint = NexoraCyanGlow)
                    Text(s.simSelectionSection, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(Modifier.height(10.dp))
                val sims = snapshot.availableSims
                if (sims.isEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(0, 1).forEach { slot ->
                            FilterChip(
                                selected = prefs.selectedSimSlot == slot,
                                onClick = { onSimSlotChange(slot) },
                                label = { Text("SIM ${slot + 1}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexoraElectricBlue,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("settings_sim_slot_$slot")
                            )
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        sims.forEach { sim ->
                            FilterChip(
                                selected = prefs.selectedSimSlot == sim.slotIndex,
                                onClick = { onSimSlotChange(sim.slotIndex) },
                                label = { Text("SIM ${sim.slotIndex + 1} · ${sim.carrierName}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexoraElectricBlue,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("settings_sim_slot_${sim.slotIndex}")
                            )
                        }
                    }
                }
            }
        }

        // Smart Network Engine Settings
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                SectionHeader(title = s.engineSection)
                Spacer(Modifier.height(10.dp))

                SettingsSwitchRow(
                    title = s.enableSmartEngine,
                    desc = s.enableSmartEngineDesc,
                    checked = prefs.smartEngineEnabled,
                    onCheckedChange = onSmartEngineToggle,
                    testTag = "switch_smart_engine"
                )
                Spacer(Modifier.height(10.dp))
                SettingsSwitchRow(
                    title = s.enableCallProtection,
                    desc = s.enableCallProtectionDesc,
                    checked = prefs.callProtectionEnabled,
                    onCheckedChange = onCallProtectionToggle,
                    testTag = "switch_call_protection"
                )
                Spacer(Modifier.height(12.dp))
                Text(s.refreshIntervalLabel, style = MaterialTheme.typography.labelLarge, color = NexoraTextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 5, 10).forEach { sec ->
                        FilterChip(
                            selected = prefs.refreshIntervalSec == sec,
                            onClick = { onRefreshIntervalChange(sec) },
                            label = { Text("${sec}s") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NexoraElectricBlue,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("settings_interval_$sec")
                        )
                    }
                }
            }
        }

        // Permissions Card
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = NexoraCyanGlow)
                    Text(s.permissionsSection, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.phonePermLabel, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    StatusPill(
                        label = if (snapshot.hasPhonePermission) s.grantedLabel else s.missingLabel,
                        color = if (snapshot.hasPhonePermission) NexoraEmeraldBright else NexoraAmber
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.locationPermLabel, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    StatusPill(
                        label = if (snapshot.hasLocationPermission) s.grantedLabel else s.missingLabel,
                        color = if (snapshot.hasLocationPermission) NexoraEmeraldBright else NexoraAmber
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRequestPermissions,
                        colors = ButtonDefaults.buttonColors(containerColor = NexoraElectricBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("settings_grant_permissions_btn")
                    ) {
                        Text(s.grantPermissionsBtn)
                    }
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        border = BorderStroke(1.dp, NexoraCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("settings_app_info_btn")
                    ) {
                        Text(s.openSettingsBtn, color = Color.White)
                    }
                }
            }
        }

        // Tools & Quick Actions
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                SectionHeader(title = s.toolsSection)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenPhoneInfo,
                    border = BorderStroke(1.dp, NexoraCyanGlow.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_phone_info_btn")
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = NexoraCyanGlow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.phoneInfoTitle, color = Color.White)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onTriggerRecovery,
                        border = BorderStroke(1.dp, NexoraCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("settings_recovery_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = NexoraEmeraldBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.recoverConnectionBtn, color = Color.White, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onRestoreDefaultMode,
                        border = BorderStroke(1.dp, NexoraCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("settings_restore_default_btn")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, tint = NexoraAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.restoreDefaultBtn, color = Color.White, maxLines = 1)
                    }
                }
            }
        }

        // About & Transparency Card
        item {
            GlassCard(modifier = Modifier.widthIn(max = 700.dp)) {
                SectionHeader(title = s.aboutSection)
                Spacer(Modifier.height(6.dp))
                KeyValueRow(label = "App", value = "NEXORA 5G · v1.0", monoValue = true)
                KeyValueRow(label = s.packageNameLabel, value = "com.nexora.network", monoValue = true)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = s.honestyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = NexoraTextMuted
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = NexoraTextSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NexoraEmeraldBright.copy(alpha = 0.7f)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
