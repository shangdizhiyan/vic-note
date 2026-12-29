package com.vic.note.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.vic.note.model.MindMapNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * High-resolution offscreen XMind renderer shared by:
 * 1) One-tap 2.5x Ultra-HD PNG image export/share (independent of small phone screen size)
 * 2) Vector PDF MindMap rendering inside NoteExportEngine
 */
object MindMapExporter {

    fun drawXMindOnCanvas(
        canvas: Canvas,
        root: MindMapNode,
        bounds: RectF,
        darkMode: Boolean = false,
        drawWatermark: Boolean = false
    ) {
        val theme = MindMapTheme.fromId(root.themeId)
        val layout = MindMapEngine.computeLayout(root)
        val byId = layout.nodes.associateBy { it.node.id }

        val bgColor = if (darkMode) theme.canvasDarkHex.toInt() else theme.canvasLightHex.toInt()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(bounds, 12f, 12f, bgPaint)

        val pad = 16f
        val availW = (bounds.width() - pad * 2).coerceAtLeast(1f)
        val availH = (bounds.height() - pad * 2).coerceAtLeast(1f)
        val scale = minOf(
            availW / layout.totalWidth.coerceAtLeast(1f),
            availH / layout.totalHeight.coerceAtLeast(1f)
        )
        val offsetX = bounds.left + pad + (availW - layout.totalWidth * scale) / 2f
        val offsetY = bounds.top + pad + (availH - layout.totalHeight * scale) / 2f

        val branchColors = theme.branchColorsHex.map { it.toInt() }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)

        // 1. Draw XMind tapered organic curves / orthogonal org connectors
        layout.nodes.forEach { item ->
            val parent = item.parentId?.let { byId[it] } ?: return@forEach
            val accent = branchColors[Math.floorMod(item.node.colorIndex, branchColors.size)]
            linePaint.color = accent
            linePaint.strokeWidth = when (item.depth) {
                1 -> 4.0f
                2 -> 2.4f
                else -> 1.8f
            }

            if (layout.layoutType == MindMapLayoutType.ORG_DOWN) {
                val sx = parent.x + parent.width / 2f
                val sy = parent.y + parent.height / 2f
                val ex = item.x + item.width / 2f
                val ey = item.y - item.height / 2f
                val midY = (sy + ey) / 2f
                val p = Path().apply {
                    moveTo(sx, sy)
                    lineTo(sx, midY)
                    lineTo(ex, midY)
                    lineTo(ex, ey)
                }
                canvas.drawPath(p, linePaint)
            } else {
                val isLeft = item.side < 0
                val sx = when {
                    parent.depth == 0 && isLeft -> parent.x + 8f
                    parent.depth == 0 -> parent.x + parent.width - 8f
                    isLeft -> parent.x
                    else -> parent.x + parent.width
                }
                val sy = if (parent.depth >= 2) parent.y + parent.height / 2f - 4f else parent.y
                val ex = if (isLeft) item.x + item.width else item.x
                val ey = if (item.depth >= 2) item.y + item.height / 2f - 4f else item.y
                val midX = (sx + ex) / 2f

                val p = Path().apply {
                    moveTo(sx, sy)
                    cubicTo(midX, sy, midX, ey, ex, ey)
                }
                canvas.drawPath(p, linePaint)
            }
        }

        // 2. Draw 3-tier XMind nodes: Central Pill, Primary Card, Secondary Underline
        layout.nodes.forEach { item ->
            val accent = branchColors[Math.floorMod(item.node.colorIndex, branchColors.size)]
            val top = item.y - item.height / 2f
            val rect = RectF(item.x, top, item.x + item.width, top + item.height)

            when {
                item.depth == 0 -> {
                    // Central Topic Pill
                    fillPaint.color = Color.argb(28, 0, 0, 0)
                    canvas.drawRoundRect(RectF(rect.left, rect.top + 3f, rect.right, rect.bottom + 3f), 18f, 18f, fillPaint)
                    fillPaint.color = theme.rootFillHex.toInt()
                    canvas.drawRoundRect(rect, 18f, 18f, fillPaint)
                    textPaint.color = Color.WHITE
                    textPaint.textSize = 17f
                    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                item.depth == 1 || layout.layoutType == MindMapLayoutType.ORG_DOWN -> {
                    // Primary Branch Card
                    fillPaint.color = if (darkMode) Color.parseColor("#1D222D") else Color.WHITE
                    canvas.drawRoundRect(rect, 13f, 13f, fillPaint)
                    borderPaint.color = accent
                    borderPaint.strokeWidth = 2.2f
                    canvas.drawRoundRect(rect, 13f, 13f, borderPaint)
                    textPaint.color = if (darkMode) Color.parseColor("#F3F4F6") else Color.parseColor("#1C1917")
                    textPaint.textSize = 14.5f
                    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                else -> {
                    // XMind Underline-Style Sub-node (clean, airy, zero box clutter)
                    val lineY = rect.bottom - 4f
                    linePaint.color = accent
                    linePaint.strokeWidth = 2.0f
                    canvas.drawLine(rect.left, lineY, rect.right, lineY, linePaint)
                    textPaint.color = if (darkMode) Color.parseColor("#E5E7EB") else Color.parseColor("#292524")
                    textPaint.textSize = 13.5f
                    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
            }

            // Draw wrapped lines
            val lineH = if (item.depth == 0) 22f else if (item.depth == 1) 19f else 17.5f
            val totalTextH = item.lines.size * lineH
            var textY = item.y - totalTextH / 2f + lineH * 0.78f
            if (item.depth >= 2 && layout.layoutType != MindMapLayoutType.ORG_DOWN) {
                textY -= 3f
            }
            item.lines.forEach { line ->
                val tw = textPaint.measureText(line)
                val tx = when {
                    item.depth <= 1 || layout.layoutType == MindMapLayoutType.ORG_DOWN -> rect.centerX() - tw / 2f
                    item.side < 0 -> rect.right - tw - 6f
                    else -> rect.left + 6f
                }
                canvas.drawText(line, tx, textY, textPaint)
                textY += lineH
            }

            // Draw collapse count dot if collapsed
            if (item.node.collapsed && item.node.children.isNotEmpty()) {
                val hiddenCount = MindMapEngine.countDescendants(item.node)
                val dotX = when {
                    layout.layoutType == MindMapLayoutType.ORG_DOWN -> rect.centerX()
                    item.side < 0 -> rect.left - 12f
                    else -> rect.right + 12f
                }
                val dotY = if (layout.layoutType == MindMapLayoutType.ORG_DOWN) rect.bottom + 12f else item.y
                fillPaint.color = accent
                canvas.drawCircle(dotX, dotY, 10f, fillPaint)
                textPaint.color = Color.WHITE
                textPaint.textSize = 10f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                val cntStr = hiddenCount.toString()
                canvas.drawText(cntStr, dotX - textPaint.measureText(cntStr) / 2f, dotY + 3.5f, textPaint)
            }
        }

        canvas.restore()

        if (drawWatermark) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(110, 120, 113, 108)
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val wm = "Vic Note · XMind Map"
            canvas.drawText(wm, bounds.right - wmPaint.measureText(wm) - 24f, bounds.bottom - 20f, wmPaint)
        }
    }

    suspend fun exportMindMapPngAndShare(
        context: Context,
        root: MindMapNode,
        darkMode: Boolean = false
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val layout = MindMapEngine.computeLayout(root)
            val scale = 2.4f
            val bmpW = (layout.totalWidth * scale).toInt().coerceIn(960, 4200)
            val bmpH = (layout.totalHeight * scale).toInt().coerceIn(640, 4200)

            val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawXMindOnCanvas(
                canvas = canvas,
                root = root,
                bounds = RectF(0f, 0f, bmpW.toFloat(), bmpH.toFloat()),
                darkMode = darkMode,
                drawWatermark = true
            )

            val safeName = root.label.ifBlank { "VicNote_MindMap" }
                .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
                .take(40)
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "${safeName}_MindMap.png")
            outFile.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${root.label} - 思维导图")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "分享或保存高清思维导图 PNG").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            outFile
        }
    }
}
