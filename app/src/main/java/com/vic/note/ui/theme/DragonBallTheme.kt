package com.vic.note.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class DragonPalette(
    val gokuOrange: Color,
    val kameBlue: Color,
    val dragonGold: Color,
    val starRed: Color,
    val radarGreen: Color,
    val capsuleCyan: Color,
    val inkBorder: Color,
    val hardShadow: Color,
    val paperBackground: Color,
    val cardSurface: Color,
    val mutedText: Color,
    val isDark: Boolean
)

/**
 * Minimalist Fine-Paper Light Palette (Craft / Apple Notes / Flomo inspired).
 * Warm ivory paper canvas, whisper-thin hairline borders, restrained Dragon Ball amber accent.
 */
val LightDragonPalette = DragonPalette(
    gokuOrange = Color(0xFFE06319),
    kameBlue = Color(0xFF2C4A7A),
    dragonGold = Color(0xFFC88A16),
    starRed = Color(0xFFCC3B33),
    radarGreen = Color(0xFF1F8A61),
    capsuleCyan = Color(0xFF217CA3),
    inkBorder = Color(0xFFE4DED5),
    hardShadow = Color(0xFF1C1917),
    paperBackground = Color(0xFFFAF8F4),
    cardSurface = Color(0xFFFFFFFF),
    mutedText = Color(0xFF78716C),
    isDark = false
)

/**
 * Minimalist Obsidian-Ink Dark Palette.
 * Deep charcoal paper canvas, subtle elevated slate cards, soft warm off-white typography.
 */
val DarkDragonPalette = DragonPalette(
    gokuOrange = Color(0xFFF0803C),
    kameBlue = Color(0xFF5B82C2),
    dragonGold = Color(0xFFE3B34C),
    starRed = Color(0xFFE55B54),
    radarGreen = Color(0xFF34C78B),
    capsuleCyan = Color(0xFF58B4D9),
    inkBorder = Color(0xFF2A2F3A),
    hardShadow = Color(0xFF000000),
    paperBackground = Color(0xFF111317),
    cardSurface = Color(0xFF191C22),
    mutedText = Color(0xFF8C929F),
    isDark = true
)

val LocalDragonPalette = staticCompositionLocalOf { LightDragonPalette }

private val LightColors = lightColorScheme(
    primary = Color(0xFFE06319),
    onPrimary = Color.White,
    secondary = Color(0xFF2C4A7A),
    onSecondary = Color.White,
    tertiary = Color(0xFF1F8A61),
    onTertiary = Color.White,
    background = Color(0xFFFAF8F4),
    onBackground = Color(0xFF1C1917),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1917),
    surfaceVariant = Color(0xFFF2EEE7),
    onSurfaceVariant = Color(0xFF6B655F),
    outline = Color(0xFFE4DED5)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF0803C),
    onPrimary = Color(0xFF1A0D00),
    secondary = Color(0xFF5B82C2),
    onSecondary = Color.White,
    tertiary = Color(0xFF34C78B),
    onTertiary = Color(0xFF062116),
    background = Color(0xFF111317),
    onBackground = Color(0xFFF2EFEA),
    surface = Color(0xFF191C22),
    onSurface = Color(0xFFF2EFEA),
    surfaceVariant = Color(0xFF22262E),
    onSurfaceVariant = Color(0xFFA0A6B4),
    outline = Color(0xFF2A2F3A)
)

private val VicNoteTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    )
)

@Composable
fun VicNoteTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkDragonPalette else LightDragonPalette
    val colorScheme = if (darkTheme) DarkColors else LightColors

    CompositionLocalProvider(LocalDragonPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VicNoteTypography,
            content = content
        )
    }
}
