package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.NetworkModeId
import com.example.data.model.SmartEngineState
import com.example.data.model.TelemetrySnapshot
import com.example.data.model.VoiceProtectionStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.signalAccentColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexoraStrings
import com.example.ui.theme.NexoraAmber
import com.example.ui.theme.NexoraAsiacellAccent
import com.example.ui.theme.NexoraCardBorder
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraEmerald
import com.example.ui.theme.NexoraEmeraldBright
import com.example.ui.theme.NexoraMidnightBg
import com.example.ui.theme.NexoraRose
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextSecondary

@Composable
fun HomeScreen(
    snapshot: TelemetrySnapshot,
    selectedMode: NetworkModeId,
    engineState: SmartEngineState,
    isRefreshing: Boolean,
    languageCode: String,
    onToggleLanguage: () -> Unit,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenMethod1: () -> Unit,
    onOpenMethod2: () -> Unit,
    onOpenMobileSettings: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onOpenDialerCode: () -> Unit,
    onCopyCode: () -> Unit,
    onSelectQuickMode: (NetworkModeId) -> Unit,
    onRestoreDefault: () -> Unit,
    onNavigateNetwork: () -> Unit,
    onNavigateAnalyzer: () -> Unit,
    onNavigateSpeedTest: () -> Unit,
    onNavigatePhoneInfo: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalNexoraStrings.current
    val isAr = s.isArabic
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_nexora_hero) else null
    val previewEmblem = if (LocalInspectionMode.current) painterResource(R.drawable.ic_nexora_emblem) else null

    val infinite = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    val signalColor = signalAccentColor(snapshot.signalDbm)
    val callsColor = when (snapshot.voiceProtection) {
        VoiceProtectionStatus.PROTECTED -> NexoraEmeraldBright
        VoiceProtectionStatus.AT_RISK -> NexoraRose
        VoiceProtectionStatus.UNKNOWN -> NexoraAmber
    }
    val callsText = when (snapshot.voiceProtection) {
        VoiceProtectionStatus.PROTECTED -> s.callsProtected
        VoiceProtectionStatus.AT_RISK -> s.callsAtRisk
        VoiceProtectionStatus.UNKNOWN -> s.callsUnknown
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Compact Glowing Top Brand & Live Status Strip
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(NexoraCyanGlow.copy(alpha = 0.65f), NexoraElectricBlue.copy(alpha = 0.45f))
                            )
                        ),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                AsyncImage(
                    model = R.drawable.img_nexora_hero,
                    contentDescription = "NEXORA 5G banner",
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    NexoraMidnightBg.copy(alpha = 0.94f),
                                    NexoraMidnightBg.copy(alpha = 0.72f),
                                    NexoraMidnightBg.copy(alpha = 0.40f)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = R.drawable.ic_nexora_emblem,
                                contentDescription = "NEXORA 5G icon",
                                placeholder = previewEmblem,
                                error = previewEmblem,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .border(1.dp, NexoraCyanGlow.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "NEXORA 5G",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = if (isAr) "التحكم الكامل بشبكة 4G / 5G" else "4G / 5G Switcher Master",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexoraCyanGlow
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleLanguage,
                                modifier = Modifier.testTag("home_language_toggle")
                            ) {
                                Icon(
                                    Icons.Filled.Language,
                                    contentDescription = if (languageCode == "ar") "English" else "العربية",
                                    tint = NexoraCyanGlow,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("home_refresh_button")
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = NexoraCyanGlow
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Refresh,
                                        contentDescription = s.refreshBtn,
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Live SIM / Type / dBm / Calls Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(if (snapshot.isInternetValidated) NexoraEmeraldBright else NexoraAmber)
                        )
                        Text(
                            text = "${snapshot.operatorName} · ${snapshot.dataNetworkGen}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = snapshot.signalDbm?.let { "$it dBm" } ?: "—",
                            color = signalColor,
                            leadingDot = false
                        )
                        if (snapshot.isAsiacell) {
                            StatusPill(
                                label = "ASIACELL",
                                color = NexoraAsiacellAccent,
                                leadingDot = false
                            )
                        }
                    }
                }
            }
        }

        // 2. Classic Direct Switcher Panel (THE MAIN FEATURE RIGHT UP FRONT!)
        item {
            GlassCard(
                modifier = Modifier.widthIn(max = 700.dp),
                borderColor = NexoraCyanGlow.copy(alpha = 0.6f),
                glowTint = NexoraElectricBlue,
                contentPadding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "التحويل المباشر للشبكة (4G / 5G)" else "Direct 4G / 5G Switcher",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    StatusPill(
                        label = callsText,
                        color = callsColor
                    )
                }
                Spacer(Modifier.height(12.dp))

                // BIG Classic Primary Button — Method 2 (Android 11+)
                ClassicSwitcherButton(
                    title = if (isAr) "فتح قائمة الشبكة (Method 2 · Android 11+)" else "Method 2: Android 11+ (Force LTE / 5G)",
                    subtitle = if (isAr) "يفتح شاشة Phone Info لتغيير نوع الشبكة مباشرة" else "Opens system Phone Info / Radio testing menu",
                    icon = Icons.Filled.SettingsInputAntenna,
                    gradientColors = listOf(NexoraElectricBlue, Color(0xFF0284C7)),
                    testTag = "home_method_2_btn",
                    onClick = onOpenMethod2
                )

                Spacer(Modifier.height(10.dp))

                // BIG Classic Secondary Button — Method 1 (Android 7–10)
                ClassicSwitcherButton(
                    title = if (isAr) "الطريقة الكلاسيكية (Method 1 · Android 10-)" else "Method 1: Android 10 & Below (Radio Info)",
                    subtitle = if (isAr) "مناسب للأجهزة القديمة وهواتف شاومي وسامسونج" else "Classic RadioInfo shortcut for older ROMs",
                    icon = Icons.Filled.Tune,
                    gradientColors = listOf(Color(0xFF0E7490), Color(0xFF0369A1)),
                    testTag = "home_method_1_btn",
                    onClick = onOpenMethod1
                )

                Spacer(Modifier.height(10.dp))

                // Smart 4G + Call Protection Shield CTA
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onRestoreDefault)
                        .testTag("home_smart_4g_safe_btn"),
                    color = NexoraEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NexoraEmeraldBright.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(NexoraEmeraldBright.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = NexoraEmeraldBright, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "تفعيل 4G الذكي + حماية المكالمات" else "Smart 4G + Incoming Call Safe",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = NexoraEmeraldBright
                            )
                            Text(
                                text = if (isAr) "يحفظ LTE/WCDMA/GSM لإنترنت 4G مع وصول المكالمات" else "Sets safe LTE/WCDMA/GSM profile (no call drops)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NexoraEmeraldBright, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Quick Row: Mobile Settings | Dialer *#*#4636#*#* | Internet Panel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenMobileSettings,
                        border = BorderStroke(1.dp, NexoraCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_mobile_settings_btn")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = NexoraCyanGlow, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isAr) "إعدادات الجوال" else "SIM Settings",
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenDialerCode,
                        border = BorderStroke(1.dp, NexoraCyanGlow.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_dialer_code_btn")
                    ) {
                        Icon(Icons.Filled.Dialpad, contentDescription = null, tint = NexoraCyanGlow, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "*#*#4636#*#*",
                            color = NexoraCyanGlow,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenInternetPanel,
                        border = BorderStroke(1.dp, NexoraCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_internet_panel_btn")
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = NexoraTextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isAr) "لوحة الإنترنت" else "Internet Panel",
                            color = NexoraTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onCopyCode,
                        border = BorderStroke(1.dp, NexoraCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_copy_code_btn")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = NexoraTextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isAr) "نسخ الرمز" else "Copy Code",
                            color = NexoraTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 3. Direct Quick Network Mode Selector Strip
        item {
            Column(modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth()) {
                SectionHeader(
                    title = if (isAr) "اختيار وضع الشبكة السريع" else "Quick Network Modes",
                    trailing = {
                        Text(
                            text = if (isAr) "الكل ←" else "All →",
                            style = MaterialTheme.typography.labelLarge,
                            color = NexoraCyanGlow,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onNavigateNetwork)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickModes = listOf(
                        NetworkModeId.LTE_WCDMA_GSM,
                        NetworkModeId.SMART_AUTO,
                        NetworkModeId.AUTO_5G_4G,
                        NetworkModeId.LTE_ONLY,
                        NetworkModeId.WCDMA_ONLY,
                        NetworkModeId.GSM_ONLY
                    )
                    quickModes.forEach { mode ->
                        val active = mode == selectedMode
                        val color = when {
                            active -> NexoraCyanGlow
                            !mode.callSafe -> NexoraRose
                            else -> NexoraEmeraldBright
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectQuickMode(mode) }
                                .testTag("quick_mode_${mode.name.lowercase()}"),
                            color = if (active) NexoraElectricBlue.copy(alpha = 0.35f) else Color(0xFF0F1933),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (active) NexoraCyanGlow else color.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isAr) mode.titleAr else mode.titleEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (mode.callSafe) (if (isAr) "آمن للمكالمات" else "Call Safe") else (if (isAr) "خطر مكالمات" else "No CSFB"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Permissions Prompt (compact, only shown when missing)
        if (!snapshot.hasPhonePermission || !snapshot.hasLocationPermission) {
            item {
                GlassCard(
                    modifier = Modifier.widthIn(max = 700.dp),
                    borderColor = NexoraAmber.copy(alpha = 0.65f),
                    glowTint = NexoraAmber,
                    contentPadding = 12.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = NexoraAmber)
                        Text(
                            text = if (isAr) "اسمح بصلاحيات الهاتف والموقع لقراءة قوة الإشارة وبيانات الشريحة الحقيقية" else s.grantPermissionsBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = NexoraAmber, contentColor = Color(0xFF1F1300)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("home_grant_permissions_button")
                        ) {
                            Text(s.grantPermissionsBtn, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 5. Classic 2x3 Pro Tools Grid (Phone Info, Speed Test, Signal Analyzer, Asiacell, Restore, Settings)
        item {
            Column(
                modifier = Modifier.widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = if (isAr) "أدوات الفحص والمعلومات" else "Pro Diagnostics & Tools")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeToolTile(
                        title = if (isAr) "معلومات الهاتف" else "Phone Info",
                        subtitle = if (isAr) "IMEI / SIM / LTE" else "IMEI / SIM / LTE",
                        icon = Icons.Filled.Info,
                        accent = NexoraCyanGlow,
                        testTag = "qa_phone_info",
                        onClick = onNavigatePhoneInfo,
                        modifier = Modifier.weight(1f)
                    )
                    HomeToolTile(
                        title = if (isAr) "اختبار السرعة" else "Speed Test",
                        subtitle = if (isAr) "تنزيل / رفع / Ping" else "DL / UL / Ping",
                        icon = Icons.Filled.Speed,
                        accent = NexoraEmeraldBright,
                        testTag = "qa_speed_test",
                        onClick = onNavigateSpeedTest,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeToolTile(
                        title = if (isAr) "محلل الإشارة" else "Signal Analyzer",
                        subtitle = snapshot.signalDbm?.let { "$it dBm" } ?: "dBm & Cell ID",
                        icon = Icons.Filled.GraphicEq,
                        accent = Color(0xFF38BDF8),
                        testTag = "qa_signal_analyzer",
                        onClick = onNavigateAnalyzer,
                        modifier = Modifier.weight(1f)
                    )
                    HomeToolTile(
                        title = if (snapshot.isAsiacell) (if (isAr) "دعم آسياسيل" else "Asiacell Pro") else (if (isAr) "تشخيص الشبكة" else "Network Modes"),
                        subtitle = "${snapshot.operatorName} · SIM ${snapshot.activeSlotIndex + 1}",
                        icon = if (snapshot.isAsiacell) Icons.Filled.Bolt else Icons.Filled.SimCard,
                        accent = if (snapshot.isAsiacell) NexoraAsiacellAccent else NexoraElectricBlue,
                        testTag = "qa_network_mode",
                        onClick = onNavigateNetwork,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeToolTile(
                        title = if (isAr) "إعادة الافتراضي" else "Restore Default",
                        subtitle = "LTE/WCDMA/GSM",
                        icon = Icons.Filled.Restore,
                        accent = NexoraAmber,
                        testTag = "qa_restore_default",
                        onClick = onRestoreDefault,
                        modifier = Modifier.weight(1f)
                    )
                    HomeToolTile(
                        title = if (isAr) "الإعدادات" else "Settings",
                        subtitle = if (isAr) "اللغة والشريحتان" else "Language & SIM",
                        icon = Icons.Filled.Settings,
                        accent = NexoraTextSecondary,
                        testTag = "qa_settings",
                        onClick = onNavigateSettings,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Alert Banner if Voice Risk / Weak Signal
        val alertText = if (isAr) engineState.activeAlertAr else engineState.activeAlertEn
        if (!alertText.isNullOrBlank()) {
            item {
                GlassCard(
                    modifier = Modifier.widthIn(max = 700.dp),
                    borderColor = NexoraRose.copy(alpha = 0.65f),
                    glowTint = NexoraRose,
                    onClick = onNavigateNetwork,
                    contentPadding = 12.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = NexoraRose, modifier = Modifier.size(20.dp))
                        Text(alertText, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun ClassicSwitcherButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(gradientColors))
            .border(1.dp, NexoraCyanGlow.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Filled.OpenInNew,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun HomeToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = Color(0xFF0F1A34),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = NexoraTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
