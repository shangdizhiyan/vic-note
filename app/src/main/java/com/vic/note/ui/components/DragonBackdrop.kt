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
    GOKU("悟空", "龟派武道 · 冲锋气焰", Color(0xFFE06319), Color(0xFFE9B949), R.drawable.bg_goku),
    VEGETA("贝吉塔", "赛亚王子 · 皇家雷电", Color(0xFF2C4A7A), Color(0xFF58B4D9), R.drawable.bg_vegeta),
    PICCOLO("短笛", "那美克星 · 冷静冥想", Color(0xFF1F8A61), Color(0xFF7C5CBF), R.drawable.bg_piccolo),
    GOHAN("超二悟饭", "超二觉醒 · 闪电爆发", Color(0xFF6B4EA8), Color(0xFFE3B34C), R.drawable.bg_gohan),
    TRUNKS("特兰克斯", "未来之剑 · 时空落日", Color(0xFF7A63B8), Color(0xFF58B4D9), R.drawable.bg_trunks),
    BULMA("布尔玛", "万能胶囊 · 龙珠雷达", Color(0xFF217CA3), Color(0xFF34C78B), R.drawable.bg_bulma),
    SHENRON("神龙", "七珠齐聚 · 至高必达", Color(0xFF1F8A61), Color(0xFFC88A16), R.drawable.bg_shenron)
}

/**
 * Ambient Fine-Paper Wallpaper Layer.
 * Keeps character artwork softly veiled behind a top-and-bottom paper gradient so
 * headers, notes, and floating navigation always read with museum-grade clarity.
 */
@Composable
fun DragonCharacterBackdrop(
    fighter: DragonFighterTheme,
    customImagePath: String?,
    opacity: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalDragonPalette.current
    val safeOpacity = opacity.coerceIn(0.08f, 0.85f)
    val transitionKey = if (!customImagePath.isNullOrBlank()) "custom:$customImagePath" else "art:${fighter.name}"

    Box(modifier = modifier.fillMaxSize().background(palette.paperBackground)) {
        Crossfade(
            targetState = transitionKey,
            animationSpec = tween(durationMillis = 480),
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
                // Soft fine-paper atmospheric veil: stronger at top header & bottom dock for effortless legibility
                val base = palette.paperBackground
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to base.copy(alpha = if (palette.isDark) 0.78f else 0.82f),
                                    0.22f to base.copy(alpha = if (palette.isDark) 0.42f else 0.46f),
                                    0.72f to base.copy(alpha = if (palette.isDark) 0.48f else 0.52f),
                                    1.00f to base.copy(alpha = if (palette.isDark) 0.84f else 0.88f)
                                )
                            )
                        )
                )
            }
        }
    }
}
