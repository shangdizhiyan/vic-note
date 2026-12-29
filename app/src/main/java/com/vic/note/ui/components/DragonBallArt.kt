package com.vic.note.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.ui.theme.LocalDragonPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Refined procedural 1..7 star Dragon Ball emblem with delicate warm rim & soft specular glow.
 */
@Composable
fun DragonBallBadge(
    stars: Int,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val clamped = stars.coerceIn(1, 7)

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE794),
                    Color(0xFFF6B024),
                    Color(0xFFE06814)
                ),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.25f
            ),
            radius = radius * 0.94f,
            center = center
        )

        drawCircle(
            color = Color(0xFF9A3D08).copy(alpha = 0.35f),
            radius = radius * 0.94f,
            center = center,
            style = Stroke(width = (radius * 0.08f).coerceAtLeast(1f))
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = radius * 0.20f,
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f)
        )

        val coords: List<Pair<Float, Float>> = when (clamped) {
            1 -> listOf(0f to 0f)
            2 -> listOf(-0.28f to -0.15f, 0.28f to 0.15f)
            3 -> listOf(0f to -0.32f, -0.30f to 0.22f, 0.30f to 0.22f)
            4 -> listOf(0f to -0.34f, -0.33f to 0.02f, 0.33f to 0.02f, 0f to 0.34f)
            5 -> listOf(
                0f to -0.38f, -0.36f to -0.06f, 0.36f to -0.06f,
                -0.24f to 0.32f, 0.24f to 0.32f
            )
            6 -> listOf(
                0f to -0.40f, -0.36f to -0.18f, 0.36f to -0.18f,
                -0.36f to 0.20f, 0.36f to 0.20f, 0f to 0.40f
            )
            else -> listOf(
                0f to 0f,
                0f to -0.44f, -0.38f to -0.22f, 0.38f to -0.22f,
                -0.38f to 0.22f, 0.38f to 0.22f, 0f to 0.44f
            )
        }

        val starRadius = when {
            clamped <= 2 -> radius * 0.24f
            clamped <= 4 -> radius * 0.19f
            else -> radius * 0.15f
        }

        coords.forEach { (nx, ny) ->
            drawFivePointStar(
                center = Offset(center.x + nx * radius, center.y + ny * radius),
                outerRadius = starRadius,
                color = Color(0xFFC82820)
            )
        }
    }
}

private fun DrawScope.drawFivePointStar(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val innerRadius = outerRadius * 0.42f
    val path = Path()
    for (i in 0 until 10) {
        val angleRad = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angleRad)).toFloat()
        val y = center.y + (r * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

/**
 * Clean minimalist Dragon Radar badge.
 */
@Composable
fun DragonRadarIcon(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    val palette = LocalDragonPalette.current
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(color = Color(0xFF10382A), radius = r * 0.92f, center = c)
        drawCircle(
            color = palette.radarGreen.copy(alpha = 0.85f),
            radius = r * 0.60f,
            center = c,
            style = Stroke(width = 1.2f)
        )
        drawLine(
            color = palette.radarGreen.copy(alpha = 0.40f),
            start = Offset(c.x - r * 0.82f, c.y),
            end = Offset(c.x + r * 0.82f, c.y),
            strokeWidth = 1.1f
        )
        drawLine(
            color = palette.radarGreen.copy(alpha = 0.40f),
            start = Offset(c.x, c.y - r * 0.82f),
            end = Offset(c.x, c.y + r * 0.82f),
            strokeWidth = 1.1f
        )
        drawCircle(color = Color(0xFFF6C445), radius = r * 0.13f, center = Offset(c.x + r * 0.28f, c.y - r * 0.24f))
        drawCircle(color = Color(0xFFF6C445), radius = r * 0.10f, center = Offset(c.x - r * 0.26f, c.y + r * 0.26f))
    }
}

/**
 * Craft / Apple Notes inspired fine-paper surface card.
 * Whisper-thin 0.7dp hairline border, soft natural elevation, generous breathing padding.
 */
@Composable
fun MangaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalDragonPalette.current
    val shape = RoundedCornerShape(18.dp)
    val bg = containerColor ?: palette.cardSurface.copy(alpha = if (palette.isDark) 0.90f else 0.94f)
    val stroke = borderColor?.copy(alpha = if (palette.isDark) 0.45f else 0.35f) ?: palette.inkBorder

    Surface(
        shape = shape,
        color = bg,
        shadowElevation = if (palette.isDark) 1.dp else 2.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(if (borderColor != null) 1.dp else 0.7.dp, stroke),
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

/**
 * Soft minimalist tag/badge pill without harsh heavy borders.
 */
@Composable
fun CapsulePill(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalDragonPalette.current
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(accentColor.copy(alpha = if (palette.isDark) 0.16f else 0.10f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(shape)
                .background(accentColor.copy(alpha = 0.85f))
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (palette.isDark) accentColor.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
