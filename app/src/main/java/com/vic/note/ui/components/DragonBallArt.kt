package com.vic.note.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * Pure vector-drawn 1..7 star Dragon Ball emblem (original procedural art, zero copyrighted assets).
 */
@Composable
fun DragonBallBadge(
    stars: Int,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val clamped = stars.coerceIn(1, 7)
    val palette = LocalDragonPalette.current

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Glowing golden-orange orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE57F),
                    Color(0xFFFFB300),
                    Color(0xFFFF6D00)
                ),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.25f
            ),
            radius = radius * 0.94f,
            center = center
        )

        // Comic ink rim
        drawCircle(
            color = palette.inkBorder,
            radius = radius * 0.94f,
            center = center,
            style = Stroke(width = radius * 0.11f)
        )

        // Glossy specular highlight
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = radius * 0.22f,
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.34f)
        )

        // Star layout coordinates in normalized [-1, 1] orb space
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
            clamped <= 2 -> radius * 0.25f
            clamped <= 4 -> radius * 0.20f
            else -> radius * 0.16f
        }

        coords.forEach { (nx, ny) ->
            drawFivePointStar(
                center = Offset(center.x + nx * radius, center.y + ny * radius),
                outerRadius = starRadius,
                color = palette.starRed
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
 * Pure vector Dragon Radar badge for search & header accents.
 */
@Composable
fun DragonRadarIcon(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val palette = LocalDragonPalette.current
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(color = Color(0xFF0A3D2C), radius = r * 0.92f, center = c)
        drawCircle(
            color = palette.radarGreen,
            radius = r * 0.62f,
            center = c,
            style = Stroke(width = 1.5f)
        )
        drawLine(
            color = palette.radarGreen.copy(alpha = 0.55f),
            start = Offset(c.x - r * 0.85f, c.y),
            end = Offset(c.x + r * 0.85f, c.y),
            strokeWidth = 1.5f
        )
        drawLine(
            color = palette.radarGreen.copy(alpha = 0.55f),
            start = Offset(c.x, c.y - r * 0.85f),
            end = Offset(c.x, c.y + r * 0.85f),
            strokeWidth = 1.5f
        )
        drawCircle(
            color = palette.inkBorder,
            radius = r * 0.92f,
            center = c,
            style = Stroke(width = 2.2f)
        )
        // Radar blip dots
        drawCircle(color = Color(0xFFFFD60A), radius = r * 0.14f, center = Offset(c.x + r * 0.30f, c.y - r * 0.25f))
        drawCircle(color = Color(0xFFFFD60A), radius = r * 0.11f, center = Offset(c.x - r * 0.28f, c.y + r * 0.28f))
    }
}

/**
 * Manga-panel styled card with crisp border and offset shadow.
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
    val shape = RoundedCornerShape(16.dp)
    val bg = containerColor ?: palette.cardSurface.copy(alpha = if (palette.isDark) 0.78f else 0.84f)
    val stroke = borderColor ?: palette.inkBorder

    Box(modifier = modifier) {
        // Hard comic offset shadow layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 4.dp)
                .clip(shape)
                .background(palette.hardShadow.copy(alpha = if (palette.isDark) 0.55f else 0.18f))
        )
        Surface(
            shape = shape,
            color = bg,
            border = BorderStroke(if (borderColor != null) 2.dp else 1.5.dp, stroke),
            modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                content = content
            )
        }
    }
}

/**
 * Capsule pill badge inspired by Hoi-Poi Capsules.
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
            .background(accentColor.copy(alpha = if (palette.isDark) 0.22f else 0.14f))
            .border(1.2.dp, accentColor.copy(alpha = 0.85f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(shape)
                .background(accentColor)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (palette.isDark) accentColor.copy(alpha = 0.95f) else palette.inkBorder,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
