package com.velocity.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object CrystalColors {
    val AbyssTop = Color(0xFF040711)
    val AbyssBottom = Color(0xFF0A1022)
    val GlassSurface = Color(0xB80E162A)
    val GlassSurfaceElevated = Color(0xD4141F3A)
    val GlassSurfaceIncognito = Color(0xCC18112B)

    val CyanGlow = Color(0xFF00F0FF)
    val IceBlue = Color(0xFF38BDF8)
    val VioletPrism = Color(0xFF8B5CF6)
    val MagentaSpark = Color(0xFFD946EF)
    val EmeraldDone = Color(0xFF10B981)
    val AmberRetry = Color(0xFFF59E0B)
    val RoseError = Color(0xFFF43F5E)

    val TextPrimary = Color(0xFFF0F7FF)
    val TextSecondary = Color(0xFF94A8C7)
    val TextMuted = Color(0xFF5D708F)

    val BorderSpecular = Color(0x38FFFFFF)
    val BorderCyan = Color(0x7000F0FF)
    val BorderViolet = Color(0x558B5CF6)
}

private val VelocityColorScheme = darkColorScheme(
    primary = CrystalColors.CyanGlow,
    onPrimary = CrystalColors.AbyssTop,
    secondary = CrystalColors.VioletPrism,
    onSecondary = Color.White,
    tertiary = CrystalColors.IceBlue,
    background = CrystalColors.AbyssTop,
    onBackground = CrystalColors.TextPrimary,
    surface = Color(0xFF0D1526),
    onSurface = CrystalColors.TextPrimary,
    surfaceVariant = Color(0xFF15203B),
    onSurfaceVariant = CrystalColors.TextSecondary,
    error = CrystalColors.RoseError,
    onError = Color.White
)

private val VelocityTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.4).sp,
        color = CrystalColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = (-0.2).sp,
        color = CrystalColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = CrystalColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        color = CrystalColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp,
        color = CrystalColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = CrystalColors.CyanGlow
    )
)

@Composable
fun VelocityCrystalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VelocityColorScheme,
        typography = VelocityTypography,
        content = content
    )
}
