package com.vic.note.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.vic.note.R
import com.vic.note.ui.theme.LocalDragonPalette

enum class DragonFighterTheme(
    val displayName: String,
    val titleTag: String,
    val primaryAura: Color,
    val secondaryAura: Color,
    @DrawableRes val drawableRes: Int
) {
    GOKU("悟空", "龟派武道 · 冲锋气焰", Color(0xFFFF6B00), Color(0xFFFFC300), R.drawable.bg_goku),
    VEGETA("贝吉塔", "赛亚王子 · 皇家雷电", Color(0xFF1D4ED8), Color(0xFF38BDF8), R.drawable.bg_vegeta),
    PICCOLO("短笛", "那美克星 · 冷静冥想", Color(0xFF00A86B), Color(0xFF7C3AED), R.drawable.bg_piccolo),
    GOHAN("超二悟饭", "超二觉醒 · 闪电爆发", Color(0xFF6D28D9), Color(0xFFFACC15), R.drawable.bg_gohan),
    TRUNKS("特兰克斯", "未来之剑 · 时空落日", Color(0xFF8B5CF6), Color(0xFF38BDF8), R.drawable.bg_trunks),
    BULMA("布尔玛", "万能胶囊 · 龙珠雷达", Color(0xFF0096C7), Color(0xFF00E08A), R.drawable.bg_bulma),
    SHENRON("神龙", "七珠齐聚 · 至高必达", Color(0xFF059669), Color(0xFFFFB703), R.drawable.bg_shenron)
}

/**
 * Full-screen high-definition anime Dragon Ball character wallpaper engine with smooth crossfade.
 * Uses real anime character illustrations (built-in 7 HD wallpapers + optional user gallery pack).
 */
@Composable
fun DragonCharacterBackdrop(
    fighter: DragonFighterTheme,
    customImagePath: String?,
    opacity: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalDragonPalette.current
    val safeOpacity = opacity.coerceIn(0.15f, 0.88f)
    val transitionKey = if (!customImagePath.isNullOrBlank()) "custom:$customImagePath" else "art:${fighter.name}"

    Box(modifier = modifier.fillMaxSize().background(palette.paperBackground)) {
        Crossfade(
            targetState = transitionKey,
            animationSpec = tween(durationMillis = 450),
            label = "dragon_hd_backdrop_crossfade"
        ) { key ->
            val model: Any = if (key.startsWith("custom:")) {
                toMediaUri(key.removePrefix("custom:"))
            } else {
                val resolved = DragonFighterTheme.entries.firstOrNull { "art:${it.name}" == key } ?: fighter
                resolved.drawableRes
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = model,
                    contentDescription = fighter.displayName,
                    contentScale = ContentScale.Crop,
                    alpha = safeOpacity,
                    modifier = Modifier.fillMaxSize()
                )
                // Gentle readability gradient so notes stay crisp without hiding the artwork
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    palette.paperBackground.copy(alpha = if (palette.isDark) 0.20f else 0.14f),
                                    palette.paperBackground.copy(alpha = if (palette.isDark) 0.36f else 0.24f)
                                )
                            )
                        )
                )
            }
        }
    }
}
