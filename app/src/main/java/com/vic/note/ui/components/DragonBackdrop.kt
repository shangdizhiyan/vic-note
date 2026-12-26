package com.vic.note.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.vic.note.ui.theme.LocalDragonPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class DragonFighterTheme(
    val displayName: String,
    val titleTag: String,
    val primaryAura: Color,
    val secondaryAura: Color
) {
    GOKU("悟空", "龟派武道 · 冲锋气焰", Color(0xFFFF6B00), Color(0xFFFFC300)),
    VEGETA("贝吉塔", "赛亚王子 · 皇家雷电", Color(0xFF1D4ED8), Color(0xFF38BDF8)),
    PICCOLO("短笛", "那美克星 · 冷静冥想", Color(0xFF00A86B), Color(0xFF7C3AED)),
    GOHAN("悟饭", "超二觉醒 · 闪电爆发", Color(0xFF6D28D9), Color(0xFFFACC15)),
    BULMA("布尔玛 · 万能胶囊", "胶囊科技 · 龙珠雷达", Color(0xFF0096C7), Color(0xFF00E08A)),
    TRUNKS("特兰克斯", "未来之剑 · 时空波纹", Color(0xFF8B5CF6), Color(0xFF38BDF8)),
    SHENRON("神龙", "七珠齐聚 · 至高必达", Color(0xFF059669), Color(0xFFFFB703))
}

/**
 * Dynamic full-screen Dragon Ball character wallpaper layer with Crossfade transitions.
 * Supports both built-in original procedural anime vector art (zero copyright risk) and
 * user-imported custom local wallpaper images stored purely on device.
 */
@Composable
fun DragonCharacterBackdrop(
    fighter: DragonFighterTheme,
    customImagePath: String?,
    opacity: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalDragonPalette.current
    val safeOpacity = opacity.coerceIn(0.05f, 0.55f)
    val transitionKey = if (!customImagePath.isNullOrBlank()) "custom:$customImagePath" else "art:${fighter.name}"

    Box(modifier = modifier.fillMaxSize().background(palette.paperBackground)) {
        Crossfade(
            targetState = transitionKey,
            animationSpec = tween(durationMillis = 480),
            label = "dragon_backdrop_crossfade"
        ) { key ->
            if (key.startsWith("custom:")) {
                val path = key.removePrefix("custom:")
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = toMediaUri(path),
                        contentDescription = "自定义龙珠背景",
                        contentScale = ContentScale.Crop,
                        alpha = safeOpacity,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Soft readability veil
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        palette.paperBackground.copy(alpha = 0.25f),
                                        palette.paperBackground.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                }
            } else {
                val currentFighter = DragonFighterTheme.entries.firstOrNull { "art:${it.name}" == key } ?: fighter
                ProceduralFighterCanvas(
                    fighter = currentFighter,
                    alphaScale = safeOpacity * if (palette.isDark) 1.35f else 1.05f,
                    isDark = palette.isDark,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun ProceduralFighterCanvas(
    fighter: DragonFighterTheme,
    alphaScale: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseAlpha = alphaScale.coerceIn(0.08f, 0.58f)

        // 1. Ambient atmospheric aura wash
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    fighter.primaryAura.copy(alpha = baseAlpha * 0.65f),
                    fighter.secondaryAura.copy(alpha = baseAlpha * 0.22f),
                    Color.Transparent
                ),
                center = Offset(w * 0.72f, h * 0.34f),
                radius = w * 0.95f
            )
        )

        // 2. Dynamic manga speed lines radiating from character focal point
        val focal = Offset(w * 0.78f, h * 0.62f)
        for (i in 0 until 18) {
            val angle = (i * 20.0) * PI / 180.0
            val start = Offset(
                focal.x + (cos(angle) * w * 0.24f).toFloat(),
                focal.y + (sin(angle) * w * 0.24f).toFloat()
            )
            val end = Offset(
                focal.x + (cos(angle) * w * 1.15f).toFloat(),
                focal.y + (sin(angle) * w * 1.15f).toFloat()
            )
            drawLine(
                color = fighter.primaryAura.copy(alpha = baseAlpha * 0.22f),
                start = start,
                end = end,
                strokeWidth = if (i % 3 == 0) 2.5f else 1.2f
            )
        }

        // 3. Character-specific stylized anime silhouette & signature aura art
        val inkColor = if (isDark) fighter.secondaryAura.copy(alpha = baseAlpha * 0.85f)
        else fighter.primaryAura.copy(alpha = baseAlpha * 0.80f)
        val silhouetteColor = if (isDark) Color(0xFF0A0F1F).copy(alpha = baseAlpha * 0.95f)
        else Color(0xFF142850).copy(alpha = baseAlpha * 0.55f)

        when (fighter) {
            DragonFighterTheme.GOKU -> drawGokuSilhouette(w, h, silhouetteColor, inkColor, fighter.secondaryAura.copy(alpha = baseAlpha * 0.7f))
            DragonFighterTheme.VEGETA -> drawVegetaSilhouette(w, h, silhouetteColor, inkColor, fighter.secondaryAura.copy(alpha = baseAlpha * 0.8f))
            DragonFighterTheme.PICCOLO -> drawPiccoloSilhouette(w, h, silhouetteColor, inkColor, fighter.secondaryAura.copy(alpha = baseAlpha * 0.65f))
            DragonFighterTheme.GOHAN -> drawGohanSilhouette(w, h, silhouetteColor, inkColor, fighter.secondaryAura.copy(alpha = baseAlpha * 0.9f))
            DragonFighterTheme.BULMA -> drawCapsuleTechArt(w, h, inkColor, fighter.secondaryAura.copy(alpha = baseAlpha * 0.7f))
            DragonFighterTheme.TRUNKS -> drawTrunksSwordArt(w, h, silhouetteColor, inkColor, fighter.secondaryAura.copy(alpha = baseAlpha * 0.75f))
            DragonFighterTheme.SHENRON -> drawShenronArt(w, h, inkColor, fighter.secondaryAura.copy(alpha = baseAlpha * 0.85f))
        }
    }
}

private fun DrawScope.drawGokuSilhouette(w: Float, h: Float, fill: Color, stroke: Color, aura: Color) {
    // Rising Ki flame halo
    val flame = Path().apply {
        moveTo(w * 0.35f, h * 0.95f)
        quadraticTo(w * 0.42f, h * 0.52f, w * 0.68f, h * 0.24f)
        quadraticTo(w * 0.96f, h * 0.48f, w * 0.98f, h * 0.95f)
        close()
    }
    drawPath(flame, color = aura.copy(alpha = aura.alpha * 0.42f))

    // Iconic spiky hair & martial artist upper body
    val body = Path().apply {
        moveTo(w * 0.36f, h * 0.98f)
        lineTo(w * 0.45f, h * 0.66f)
        lineTo(w * 0.58f, h * 0.59f)
        // Left hair spikes
        lineTo(w * 0.42f, h * 0.55f)
        lineTo(w * 0.53f, h * 0.49f)
        lineTo(w * 0.38f, h * 0.42f)
        lineTo(w * 0.56f, h * 0.41f)
        lineTo(w * 0.48f, h * 0.30f)
        lineTo(w * 0.65f, h * 0.37f)
        lineTo(w * 0.72f, h * 0.26f)
        lineTo(w * 0.76f, h * 0.38f)
        // Right hair spikes
        lineTo(w * 0.92f, h * 0.33f)
        lineTo(w * 0.82f, h * 0.44f)
        lineTo(w * 0.96f, h * 0.49f)
        lineTo(w * 0.80f, h * 0.54f)
        lineTo(w * 0.93f, h * 0.66f)
        lineTo(w * 0.98f, h * 0.98f)
        close()
    }
    drawPath(body, color = fill)
    drawPath(body, color = stroke, style = Stroke(width = 4f))

    // Kamehameha energy orb in palm
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = aura.alpha), Color(0xFF38BDF8).copy(alpha = aura.alpha * 0.7f), Color.Transparent),
            center = Offset(w * 0.56f, h * 0.76f),
            radius = w * 0.24f
        ),
        radius = w * 0.24f,
        center = Offset(w * 0.56f, h * 0.76f)
    )
}

private fun DrawScope.drawVegetaSilhouette(w: Float, h: Float, fill: Color, stroke: Color, lightning: Color) {
    // Tall flame-shaped royal Saiyan hair + proud shoulder armor
    val silhouette = Path().apply {
        moveTo(w * 0.38f, h * 0.98f)
        lineTo(w * 0.40f, h * 0.66f)
        lineTo(w * 0.55f, h * 0.60f)
        lineTo(w * 0.54f, h * 0.44f)
        lineTo(w * 0.62f, h * 0.22f)
        lineTo(w * 0.70f, h * 0.32f)
        lineTo(w * 0.78f, h * 0.20f)
        lineTo(w * 0.84f, h * 0.36f)
        lineTo(w * 0.90f, h * 0.48f)
        lineTo(w * 0.84f, h * 0.60f)
        lineTo(w * 0.98f, h * 0.68f)
        lineTo(w * 0.98f, h * 0.98f)
        close()
    }
    drawPath(silhouette, color = fill)
    drawPath(silhouette, color = stroke, style = Stroke(width = 4f))

    // Crackling lightning bolts
    val bolt1 = Path().apply {
        moveTo(w * 0.48f, h * 0.25f)
        lineTo(w * 0.40f, h * 0.39f)
        lineTo(w * 0.48f, h * 0.41f)
        lineTo(w * 0.34f, h * 0.58f)
    }
    val bolt2 = Path().apply {
        moveTo(w * 0.88f, h * 0.24f)
        lineTo(w * 0.94f, h * 0.36f)
        lineTo(w * 0.87f, h * 0.40f)
        lineTo(w * 0.96f, h * 0.56f)
    }
    drawPath(bolt1, color = lightning, style = Stroke(width = 4.5f))
    drawPath(bolt2, color = lightning, style = Stroke(width = 4.5f))
}

private fun DrawScope.drawPiccoloSilhouette(w: Float, h: Float, fill: Color, stroke: Color, cape: Color) {
    // Flowing white-weighted cape & turban silhouette
    val capePath = Path().apply {
        moveTo(w * 0.22f, h * 0.98f)
        quadraticTo(w * 0.36f, h * 0.62f, w * 0.56f, h * 0.52f)
        lineTo(w * 0.88f, h * 0.52f)
        quadraticTo(w * 0.98f, h * 0.70f, w * 0.98f, h * 0.98f)
        close()
    }
    drawPath(capePath, color = fill)
    drawPath(capePath, color = stroke, style = Stroke(width = 3.5f))

    // Turban dome & Namekian aura rings
    drawCircle(color = cape.copy(alpha = cape.alpha * 0.55f), radius = w * 0.14f, center = Offset(w * 0.70f, h * 0.42f))
    drawCircle(color = stroke, radius = w * 0.14f, center = Offset(w * 0.70f, h * 0.42f), style = Stroke(width = 3.5f))
    drawCircle(color = stroke.copy(alpha = stroke.alpha * 0.45f), radius = w * 0.30f, center = Offset(w * 0.70f, h * 0.42f), style = Stroke(width = 2.5f))
    drawCircle(color = stroke.copy(alpha = stroke.alpha * 0.28f), radius = w * 0.46f, center = Offset(w * 0.70f, h * 0.42f), style = Stroke(width = 2f))
}

private fun DrawScope.drawGohanSilhouette(w: Float, h: Float, fill: Color, stroke: Color, sparks: Color) {
    // Sharp SSJ2 hair spikes + intense electric storm
    val hair = Path().apply {
        moveTo(w * 0.40f, h * 0.98f)
        lineTo(w * 0.46f, h * 0.64f)
        lineTo(w * 0.56f, h * 0.56f)
        lineTo(w * 0.44f, h * 0.42f)
        lineTo(w * 0.58f, h * 0.42f)
        lineTo(w * 0.54f, h * 0.24f)
        lineTo(w * 0.69f, h * 0.34f)
        lineTo(w * 0.78f, h * 0.18f)
        lineTo(w * 0.80f, h * 0.38f)
        lineTo(w * 0.94f, h * 0.36f)
        lineTo(w * 0.84f, h * 0.54f)
        lineTo(w * 0.96f, h * 0.68f)
        lineTo(w * 0.98f, h * 0.98f)
        close()
    }
    drawPath(hair, color = fill)
    drawPath(hair, color = stroke, style = Stroke(width = 4f))

    // Golden electric arcs
    for (k in 0..2) {
        val yBase = h * (0.26f + k * 0.18f)
        val arc = Path().apply {
            moveTo(w * 0.26f, yBase)
            lineTo(w * 0.38f, yBase - 26f)
            lineTo(w * 0.44f, yBase + 14f)
            lineTo(w * 0.56f, yBase - 18f)
        }
        drawPath(arc, color = sparks, style = Stroke(width = 4f))
    }
}

private fun DrawScope.drawCapsuleTechArt(w: Float, h: Float, stroke: Color, radar: Color) {
    // Giant Dragon Radar concentric grid in lower-right
    val center = Offset(w * 0.74f, h * 0.66f)
    val maxR = w * 0.44f
    listOf(1.0f, 0.72f, 0.44f).forEach { factor ->
        drawCircle(color = radar, radius = maxR * factor, center = center, style = Stroke(width = 3f))
    }
    drawLine(radar, Offset(center.x - maxR, center.y), Offset(center.x + maxR, center.y), strokeWidth = 2.2f)
    drawLine(radar, Offset(center.x, center.y - maxR), Offset(center.x, center.y + maxR), strokeWidth = 2.2f)

    // Glowing Dragon Ball blips on radar
    drawCircle(color = Color(0xFFFFD60A).copy(alpha = stroke.alpha), radius = 12f, center = Offset(center.x - maxR * 0.32f, center.y - maxR * 0.28f))
    drawCircle(color = Color(0xFFFFD60A).copy(alpha = stroke.alpha), radius = 10f, center = Offset(center.x + maxR * 0.25f, center.y + maxR * 0.18f))

    // Hoi-Poi Capsule blueprint emblem
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.12f, h * 0.72f),
        size = Size(w * 0.26f, h * 0.085f),
        cornerRadius = CornerRadius(48f, 48f),
        style = Stroke(width = 3.5f)
    )
}

private fun DrawScope.drawTrunksSwordArt(w: Float, h: Float, fill: Color, stroke: Color, glow: Color) {
    // Diagonal legendary future sword slash across background
    val blade = Path().apply {
        moveTo(w * 0.88f, h * 0.16f)
        lineTo(w * 0.94f, h * 0.20f)
        lineTo(w * 0.44f, h * 0.82f)
        lineTo(w * 0.36f, h * 0.77f)
        close()
    }
    drawPath(blade, color = fill)
    drawPath(blade, color = glow, style = Stroke(width = 4.5f))

    // Crossguard & hilt
    drawLine(color = stroke, start = Offset(w * 0.28f, h * 0.71f), end = Offset(w * 0.50f, h * 0.88f), strokeWidth = 10f)
    drawLine(color = stroke, start = Offset(w * 0.38f, h * 0.80f), end = Offset(w * 0.26f, h * 0.94f), strokeWidth = 12f)

    // Time-machine ripple circles
    drawCircle(color = glow.copy(alpha = glow.alpha * 0.4f), radius = w * 0.32f, center = Offset(w * 0.65f, h * 0.50f), style = Stroke(width = 2.5f))
}

private fun DrawScope.drawShenronArt(w: Float, h: Float, dragonGreen: Color, gold: Color) {
    // Winding mythical Shenron body curve across screen
    val dragonBody = Path().apply {
        moveTo(w * 0.05f, h * 0.88f)
        cubicTo(w * 0.25f, h * 0.58f, w * 0.45f, h * 0.95f, w * 0.65f, h * 0.62f)
        cubicTo(w * 0.82f, h * 0.34f, w * 0.42f, h * 0.32f, w * 0.78f, h * 0.20f)
    }
    drawPath(dragonBody, color = dragonGreen, style = Stroke(width = 34f))
    drawPath(dragonBody, color = gold, style = Stroke(width = 6f))

    // Seven glowing orbs floating in an arc
    for (i in 0 until 7) {
        val px = w * (0.14f + i * 0.12f)
        val py = h * (0.28f + sin(i * 0.75) * 0.06f).toFloat()
        drawCircle(color = gold.copy(alpha = gold.alpha * 0.85f), radius = 14f, center = Offset(px, py))
        drawCircle(color = Color(0xFFD91E18).copy(alpha = gold.alpha * 0.8f), radius = 4f, center = Offset(px, py))
    }
}
