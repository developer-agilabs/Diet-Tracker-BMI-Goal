package com.developer.agilabs.nutrilocal.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val EmeraldPrimary = Color(0xFF0D9488)
val EmeraldDark = Color(0xFF0F766E)
val EmeraldContainer = Color(0xFFCCFBF1)
val EmeraldOnContainer = Color(0xFF064E3B)

val CoralAccent = Color(0xFFF97316)
val CoralContainer = Color(0xFFFFEDD5)

val ProteinBlue = Color(0xFF3B82F6)
val CarbsAmber = Color(0xFFF59E0B)
val FatRose = Color(0xFFEC4899)
val FiberGreen = Color(0xFF10B981)
val WaterSky = Color(0xFF0EA5E9)

val BmiUnderweight = Color(0xFF38BDF8)
val BmiHealthy = Color(0xFF10B981)
val BmiOverweight = Color(0xFFF59E0B)
val BmiObese = Color(0xFFEF4444)

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = CoralAccent,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldOnContainer,
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE8EFED),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFFD1DDD9),
    error = Color(0xFFDC2626)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFFB923C),
    onSecondary = Color(0xFF431407),
    secondaryContainer = Color(0xFF7C2D12),
    onSecondaryContainer = Color(0xFFFFEDD5),
    background = Color(0xFF0D1413),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF15201E),
    onSurface = Color(0xFFF0FDFA),
    surfaceVariant = Color(0xFF1F2E2B),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF2D3F3B),
    error = Color(0xFFF87171)
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun NutriLocalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
