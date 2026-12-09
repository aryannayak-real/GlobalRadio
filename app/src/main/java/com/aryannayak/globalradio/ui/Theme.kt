package com.aryannayak.globalradio.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aryannayak.globalradio.R

@Immutable
data class Palette(
    val bg: Color,
    val panel: Color,
    val panelHigh: Color,
    val ink: Color,
    val muted: Color,
    val dim: Color,
    val line: Color,
    val accent: Color,
    val gold: Color
)

val DarkPalette = Palette(
    bg = Color(0xFF0A0A09),
    panel = Color(0xFF131311),
    panelHigh = Color(0xFF1C1C18),
    ink = Color(0xFFEDE8DE),
    muted = Color(0xFF9B9589),
    dim = Color(0xFF6C675D),
    line = Color(0xFF27261F),
    accent = Color(0xFFFF5A36),
    gold = Color(0xFFE3C05C)
)

val LightPalette = Palette(
    bg = Color(0xFFF2EDE2),
    panel = Color(0xFFE9E3D5),
    panelHigh = Color(0xFFDED6C4),
    ink = Color(0xFF17150F),
    muted = Color(0xFF6B6559),
    dim = Color(0xFF8C8576),
    line = Color(0xFFD2C8B5),
    accent = Color(0xFFC6401C),
    gold = Color(0xFF8A6A12)
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

val Serif = FontFamily(
    Font(R.font.instrumentserif_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.instrumentserif_italic, FontWeight.Normal, FontStyle.Italic)
)

val Grotesk = FontFamily(Font(R.font.spacegrotesk))
val Mono = FontFamily(Font(R.font.jetbrainsmono))

val MeridianTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 52.sp,
        lineHeight = 54.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 42.sp,
        lineHeight = 44.sp
    ),
    displaySmall = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 34.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 28.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = Grotesk,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = Grotesk,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 19.sp
    ),
    titleSmall = TextStyle(
        fontFamily = Grotesk,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = Grotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Grotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = Grotesk,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = Grotesk,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = Mono,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    ),
    labelSmall = TextStyle(
        fontFamily = Mono,
        fontWeight = FontWeight.Normal,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.4.sp
    )
)

val MeridianShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(5.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun MeridianTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF1A0B07),
            secondary = palette.gold,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.panelHigh,
            onSurfaceVariant = palette.muted,
            outline = palette.line,
            error = Color(0xFFFF6B6B)
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFFFFF6F1),
            secondary = palette.gold,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.panelHigh,
            onSurfaceVariant = palette.muted,
            outline = palette.line,
            error = Color(0xFFB3261E)
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MeridianTypography,
            shapes = MeridianShapes,
            content = content
        )
    }
}
