package com.hiddenvision.ai.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hiddenvision.ai.core.model.AppThemeMode

object HvColors {
    // Deep Navy Futuristic Palette
    val NavyDeep = Color(0xFF070D1A)
    val NavySurface = Color(0xFF0D1628)
    val NavyCard = Color(0xFF132038)
    val NavyCardElevated = Color(0xFF192A47)
    val BorderGlass = Color(0xFF28426E)

    // Accents
    val ElectricBlue = Color(0xFF2E86FF)
    val CyanAccent = Color(0xFF00E5FF)
    val CyanSoft = Color(0xFF1A4B63)
    val EmeraldOk = Color(0xFF10B981)
    val AmberWarn = Color(0xFFF59E0B)
    val RoseAlert = Color(0xFFF43F5E)

    // Text Dark
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    // Light Theme
    val IceBg = Color(0xFFF4F7FC)
    val IceSurface = Color(0xFFFFFFFF)
    val IceCard = Color(0xFFEDF2FA)
    val LightTextPrimary = Color(0xFF0F172A)
    val LightTextSecondary = Color(0xFF475569)
}

private val DarkColors = darkColorScheme(
    primary = HvColors.CyanAccent,
    onPrimary = HvColors.NavyDeep,
    secondary = HvColors.ElectricBlue,
    onSecondary = Color.White,
    tertiary = HvColors.EmeraldOk,
    background = HvColors.NavyDeep,
    onBackground = HvColors.TextPrimary,
    surface = HvColors.NavySurface,
    onSurface = HvColors.TextPrimary,
    surfaceVariant = HvColors.NavyCard,
    onSurfaceVariant = HvColors.TextSecondary,
    error = HvColors.RoseAlert,
    onError = Color.White,
    outline = HvColors.BorderGlass
)

private val LightColors = lightColorScheme(
    primary = HvColors.ElectricBlue,
    onPrimary = Color.White,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    tertiary = HvColors.EmeraldOk,
    background = HvColors.IceBg,
    onBackground = HvColors.LightTextPrimary,
    surface = HvColors.IceSurface,
    onSurface = HvColors.LightTextPrimary,
    surfaceVariant = HvColors.IceCard,
    onSurfaceVariant = HvColors.LightTextSecondary,
    error = HvColors.RoseAlert,
    onError = Color.White,
    outline = Color(0xFFCBD5E1)
)

private val HvTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun HiddenVisionTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = HvTypography,
        content = content
    )
}
