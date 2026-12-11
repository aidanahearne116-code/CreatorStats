package com.creatorstats.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object CsColors {
    val Background = Color(0xFF0A0E14)
    val Surface = Color(0xFF121821)
    val Card = Color(0xFF171E29)
    val CardHigh = Color(0xFF1E2735)
    val Outline = Color(0xFF263142)
    val TextPrimary = Color(0xFFE8EDF5)
    val TextMuted = Color(0xFF8A97AB)

    val Red = Color(0xFFFF3D4A)
    val Teal = Color(0xFF2DD4BF)
    val Violet = Color(0xFF8B5CF6)
    val Amber = Color(0xFFFBBF24)
    val Green = Color(0xFF34D399)
}

private val DarkColors = darkColorScheme(
    primary = CsColors.Red,
    onPrimary = Color.White,
    secondary = CsColors.Teal,
    onSecondary = Color(0xFF00201C),
    tertiary = CsColors.Violet,
    background = CsColors.Background,
    onBackground = CsColors.TextPrimary,
    surface = CsColors.Surface,
    onSurface = CsColors.TextPrimary,
    surfaceVariant = CsColors.Card,
    onSurfaceVariant = CsColors.TextMuted,
    surfaceContainer = CsColors.Surface,
    surfaceContainerHigh = CsColors.CardHigh,
    outline = CsColors.Outline,
    outlineVariant = CsColors.Outline,
    error = Color(0xFFFF6B6B)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun CreatorStatsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
