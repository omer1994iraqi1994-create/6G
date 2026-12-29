package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val NexoraDarkColorScheme = darkColorScheme(
    primary = NexoraCyanGlow,
    onPrimary = Color(0xFF001F2A),
    primaryContainer = Color(0xFF0C2A4A),
    onPrimaryContainer = NexoraCyanGlow,
    secondary = NexoraElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF142952),
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = NexoraEmerald,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = Color(0xFF063A2B),
    onTertiaryContainer = NexoraEmeraldBright,
    error = NexoraRose,
    onError = Color.White,
    errorContainer = Color(0xFF3B1219),
    onErrorContainer = Color(0xFFFCA5A5),
    background = NexoraMidnightBg,
    onBackground = NexoraTextPrimary,
    surface = NexoraDeepNavy,
    onSurface = NexoraTextPrimary,
    surfaceVariant = NexoraCardNavy,
    onSurfaceVariant = NexoraTextSecondary,
    surfaceContainerLowest = NexoraMidnightBg,
    surfaceContainerLow = NexoraDeepNavy,
    surfaceContainer = NexoraCardNavy,
    surfaceContainerHigh = NexoraCardElevated,
    surfaceContainerHighest = Color(0xFF1A2A50),
    outline = NexoraCardBorder,
    outlineVariant = Color(0x3338BDF8)
)

val NexoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NexoraTheme(
    languageCode: String = "en",
    content: @Composable () -> Unit
) {
    val isArabic = languageCode == "ar"
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = buildNexoraTypography(isArabic = isArabic)
    val strings = if (isArabic) ArabicStrings else EnglishStrings

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalNexoraStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = NexoraDarkColorScheme,
            typography = typography,
            shapes = NexoraShapes,
            content = content
        )
    }
}
