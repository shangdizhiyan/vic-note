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

val LightDragonPalette = DragonPalette(
    gokuOrange = Color(0xFFFF6B00),
    kameBlue = Color(0xFF142850),
    dragonGold = Color(0xFFFFB703),
    starRed = Color(0xFFD91E18),
    radarGreen = Color(0xFF00A86B),
    capsuleCyan = Color(0xFF0096C7),
    inkBorder = Color(0xFF1B1B24),
    hardShadow = Color(0xFF142850),
    paperBackground = Color(0xFFFFF8EE),
    cardSurface = Color(0xFFFFFFFF),
    mutedText = Color(0xFF5A6275),
    isDark = false
)

val DarkDragonPalette = DragonPalette(
    gokuOrange = Color(0xFFFF8524),
    kameBlue = Color(0xFF284B8C),
    dragonGold = Color(0xFFFFC933),
    starRed = Color(0xFFFF3B30),
    radarGreen = Color(0xFF00E08A),
    capsuleCyan = Color(0xFF38BDF8),
    inkBorder = Color(0xFF3C4A6B),
    hardShadow = Color(0xFF050811),
    paperBackground = Color(0xFF0D1321),
    cardSurface = Color(0xFF161F33),
    mutedText = Color(0xFF9AA8C7),
    isDark = true
)

val LocalDragonPalette = staticCompositionLocalOf { LightDragonPalette }

private val LightColors = lightColorScheme(
    primary = Color(0xFFFF6B00),
    onPrimary = Color.White,
    secondary = Color(0xFF142850),
    onSecondary = Color.White,
    tertiary = Color(0xFF00A86B),
    onTertiary = Color.White,
    background = Color(0xFFFFF8EE),
    onBackground = Color(0xFF161820),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF161820),
    surfaceVariant = Color(0xFFF3E8D8),
    onSurfaceVariant = Color(0xFF4F5668),
    outline = Color(0xFF1B1B24)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8524),
    onPrimary = Color(0xFF1A0D00),
    secondary = Color(0xFF3B66B8),
    onSecondary = Color.White,
    tertiary = Color(0xFF00E08A),
    onTertiary = Color(0xFF002114),
    background = Color(0xFF0D1321),
    onBackground = Color(0xFFF3F6FC),
    surface = Color(0xFF161F33),
    onSurface = Color(0xFFF3F6FC),
    surfaceVariant = Color(0xFF1F2B44),
    onSurfaceVariant = Color(0xFFA9B7D4),
    outline = Color(0xFF3C4A6B)
)

private val VicNoteTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 22.sp,
        letterSpacing = 0.2.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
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
