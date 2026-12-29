package com.vic.note.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.DragonImportanceLevel
import com.vic.note.model.MindMapNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val subtitle: String
) {
    PDF("PDF 图文文档 (.pdf)", "pdf", "application/pdf", "多页 A4 排版，含图片与矢量思维导图"),
    MARKDOWN("Markdown (.md)", "md", "text/markdown", "Obsidian / Termux 通用标准格式"),
    HTML("离线精美网页 (.html)", "html", "text/html", "自带七龙珠排版样式，浏览器直开"),
    TXT("纯文本 (.txt)", "txt", "text/plain", "极致精简通用，任意设备直接查看"),
    ZIP("完整胶囊包 (.zip)", "zip", "application/zip", "含 MD + HTML + JSON + 全部托管附件")
}

class NoteExportEngine(private val context: Context) {

    private val json = Json { prettyPrint = true; encodeDefaults = true }

    fun suggestedFileName(note: CapsuleNote, format: ExportFormat): String {
        val base = note.title.ifBlank { "VicNote_${note.id.take(6)}" }
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .take(56)
        return "$base.${format.extension}"
    }

    suspend fun exportToUri(note: CapsuleNote, format: ExportFormat, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val out = context.contentResolver.openOutputStream(targetUri)
                    ?: error("无法写入目标文件位置")
                out.use { stream ->
                    writeFormatToStream(note, format, stream)
                }
            }
        }

    suspend fun exportToCacheAndShare(note: CapsuleNote, format: ExportFormat): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val outFile = File(exportDir, suggestedFileName(note, format))
                outFile.outputStream().use { stream ->
                    writeFormatToStream(note, format, stream)
                }
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = format.mimeType
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, note.title.ifBlank { "Vic Note 导出" })
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(shareIntent, "导出 ${format.label}").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
        }

    private fun writeFormatToStream(note: CapsuleNote, format: ExportFormat, out: OutputStream) {
        when (format) {
            ExportFormat.PDF -> writePdf(note, out)
            ExportFormat.MARKDOWN -> out.write(KnowledgeGraphEngine.exportNoteAsMarkdown(note).toByteArray(StandardCharsets.UTF_8))
            ExportFormat.TXT -> out.write(exportPlainText(note).toByteArray(StandardCharsets.UTF_8))
            ExportFormat.HTML -> out.write(exportHtml(note).toByteArray(StandardCharsets.UTF_8))
            ExportFormat.ZIP -> writeCapsuleZip(note, out)
        }
    }

    fun exportPlainText(note: CapsuleNote): String {
        val level = DragonImportanceLevel.fromStars(note.starCount)
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val sb = StringBuilder()
        sb.appendLine(note.title.ifBlank { "未命名胶囊笔记" })
        sb.appendLine("重要度：${level.ballName}·${level.rankTitle} | 更新：${fmt.format(Date(note.updatedAt))}")
        if (note.tags.isNotEmpty()) sb.appendLine("标签：${note.tags.joinToString(" ") { "#$it" }}")
        sb.appendLine("========================================")
        sb.appendLine()

        note.blocks.forEach { block ->
            when (block.type) {
                BlockType.TEXT -> if (block.text.isNotBlank()) sb.appendLine(block.text).appendLine()
                BlockType.CHECKLIST -> {
                    if (block.displayName.isNotBlank()) sb.appendLine("【${block.displayName}】")
                    block.checklistItems.forEach { item ->
                        sb.appendLine("${if (item.checked) "[已完成]" else "[待办]"} ${item.text}")
                    }
                    sb.appendLine()
                }
                BlockType.TOGGLE, BlockType.CALLOUT -> {
                    sb.appendLine("【${block.displayName.ifBlank { "高亮" }}】")
                    sb.appendLine(block.text)
                    sb.appendLine()
                }
                BlockType.CODE -> {
                    sb.appendLine("--- CODE (${block.displayName}) ---")
                    sb.appendLine(block.text)
                    sb.appendLine("-------------------")
                    sb.appendLine()
                }
                BlockType.MINDMAP -> {
                    block.mindMapRoot?.let { root ->
                        sb.appendLine("【思维导图】")
                        sb.appendLine(MindMapEngine.toOutlineText(root))
                        sb.appendLine()
                    }
                }
                BlockType.DRAWING -> {
                    sb.appendLine("【手写涂鸦画板】共 ${block.drawingStrokes.size} 笔矢量手绘")
                    sb.appendLine()
                }
                else -> {
                    sb.appendLine("[${block.type.name}] ${block.displayName.ifBlank { block.uri }}")
                    if (block.uri.isNotBlank()) sb.appendLine("  路径/链接：${block.uri}")
                    if (block.text.isNotBlank()) sb.appendLine("  备注：${block.text}")
                    sb.appendLine()
                }
            }
        }
        return sb.toString()
    }

    fun exportHtml(note: CapsuleNote): String {
        val level = DragonImportanceLevel.fromStars(note.starCount)
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val sb = StringBuilder()
        sb.append(
            """
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>${esc(note.title.ifBlank { "Vic Note" })}</title>
            <style>
              body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; background:#FFF8EE; color:#181B24; max-width:820px; margin:0 auto; padding:24px; line-height:1.7; }
              .header { background:#142850; color:#fff; padding:20px 24px; border-radius:16px; border:2px solid #1B1B24; margin-bottom:20px; }
              .badge { display:inline-block; background:#FF6B00; color:#fff; padding:3px 10px; border-radius:999px; font-size:12px; font-weight:700; margin-right:6px; }
              .card { background:#fff; border:1.5px solid #1B1B24; border-radius:14px; padding:16px; margin-bottom:14px; box-shadow:3px 4px 0 rgba(20,40,80,0.16); }
              .callout { background:#FFF1E6; border-left:5px solid #FF6B00; padding:12px 16px; border-radius:10px; }
              pre { background:#0E1525; color:#E6EDF7; padding:14px; border-radius:10px; overflow-x:auto; font-size:13px; }
              .meta { color:#FFD166; font-size:13px; margin-top:6px; }
              ul.todo { list-style:none; padding-left:4px; }
            </style>
            </head>
            <body>
            <div class="header">
              <h1 style="margin:0 0 8px 0;">${esc(note.title.ifBlank { "未命名胶囊笔记" })}</h1>
              <div class="meta">
                <span class="badge">${esc(level.ballName)} · ${esc(level.rankTitle)}</span>
                更新于 ${esc(fmt.format(Date(note.updatedAt)))}
              </div>
            </div>
            """.trimIndent()
        )

        note.blocks.forEach { block ->
            sb.appendLine("<div class=\"card\">")
            when (block.type) {
                BlockType.TEXT -> sb.appendLine("<p style=\"white-space:pre-wrap;margin:0;\">${esc(block.text)}</p>")
                BlockType.CHECKLIST -> {
                    sb.appendLine("<h3>${esc(block.displayName.ifBlank { "行动清单" })}</h3><ul class=\"todo\">")
                    block.checklistItems.forEach { item ->
                        val icon = if (item.checked) "☑" else "☐"
                        sb.appendLine("<li>$icon ${esc(item.text)}</li>")
                    }
                    sb.appendLine("</ul>")
                }
                BlockType.TOGGLE -> {
                    sb.appendLine("<details open><summary><b>${esc(block.displayName.ifBlank { "折叠内容" })}</b></summary><p style=\"white-space:pre-wrap;\">${esc(block.text)}</p></details>")
                }
                BlockType.CALLOUT -> {
                    sb.appendLine("<div class=\"callout\"><b>⚡ ${esc(block.displayName.ifBlank { "关键洞察" })}</b><p style=\"white-space:pre-wrap;margin:6px 0 0 0;\">${esc(block.text)}</p></div>")
                }
                BlockType.CODE -> {
                    sb.appendLine("<div><b>代码 (${esc(block.displayName)})</b></div><pre><code>${esc(block.text)}</code></pre>")
                }
                BlockType.MINDMAP -> {
                    block.mindMapRoot?.let { root ->
                        sb.appendLine("<h3>🧠 思维导图：${esc(root.label)}</h3><pre>${esc(MindMapEngine.toOutlineText(root))}</pre>")
                    }
                }
                BlockType.DRAWING -> {
                    sb.appendLine("<h3>🎨 手写涂鸦（${block.drawingStrokes.size} 笔）</h3>")
                    sb.appendLine(buildDrawingSvg(block.drawingStrokes))
                }
                else -> {
                    sb.appendLine("<b>[${esc(block.type.name)}] ${esc(block.displayName.ifBlank { block.uri })}</b>")
                    if (block.uri.isNotBlank()) sb.appendLine("<div><small>${esc(block.uri)}</small></div>")
                    if (block.text.isNotBlank()) sb.appendLine("<p>${esc(block.text)}</p>")
                }
            }
            sb.appendLine("</div>")
        }

        sb.appendLine("</body></html>")
        return sb.toString()
    }

    private fun writeCapsuleZip(note: CapsuleNote, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("note.md"))
            zip.write(KnowledgeGraphEngine.exportNoteAsMarkdown(note).toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("note.html"))
            zip.write(exportHtml(note).toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("note.json"))
            zip.write(json.encodeToString(note).toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()

            val addedNames = HashSet<String>()
            note.blocks.forEach { block ->
                val path = block.localCachedPath
                if (path.isNotBlank()) {
                    val file = File(path)
                    if (file.exists() && file.isFile) {
                        var entryName = "attachments/${file.name}"
                        if (!addedNames.add(entryName)) {
                            entryName = "attachments/${block.id.take(6)}_${file.name}"
                        }
                        zip.putNextEntry(ZipEntry(entryName))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
    }

    private fun writePdf(note: CapsuleNote, out: OutputStream) {
        val pageWidth = 595
        val pageHeight = 842
        val marginX = 40f
        val contentWidth = (pageWidth - marginX * 2).toInt()
        val bottomLimit = pageHeight - 48f

        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 44f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD166")
            textSize = 10.5f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181B24")
            textSize = 11.5f
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#142850")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6EDF7")
            textSize = 9.5f
            typeface = Typeface.MONOSPACE
        }
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        fun ensureSpace(needed: Float) {
            if (y + needed > bottomLimit) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 44f
            }
        }

        fun drawWrappedText(text: String, paint: TextPaint, width: Int, startX: Float = marginX): Float {
            if (text.isEmpty()) return 0f
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(60))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1f)
                .build()
            ensureSpace(minOf(layout.height.toFloat(), 140f))
            // Draw line by line if a very tall paragraph spans pages
            if (y + layout.height <= bottomLimit) {
                canvas.save()
                canvas.translate(startX, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height
            } else {
                for (lineIdx in 0 until layout.lineCount) {
                    val lineStart = layout.getLineStart(lineIdx)
                    val lineEnd = layout.getLineEnd(lineIdx)
                    val lineStr = text.substring(lineStart, lineEnd).trimEnd('\n')
                    val lineH = (layout.getLineBottom(lineIdx) - layout.getLineTop(lineIdx)).toFloat()
                    ensureSpace(lineH + 4f)
                    canvas.drawText(lineStr, startX, y + lineH - 4f, paint)
                    y += lineH
                }
            }
            return layout.height.toFloat()
        }

        // Draw Dragon Ball Styled Banner Header
        val level = DragonImportanceLevel.fromStars(note.starCount)
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        boxPaint.color = Color.parseColor("#142850")
        canvas.drawRoundRect(RectF(marginX, y, pageWidth - marginX, y + 66f), 12f, 12f, boxPaint)
        boxPaint.color = Color.parseColor("#FF6B00")
        canvas.drawRoundRect(RectF(marginX, y, marginX + 8f, y + 66f), 4f, 4f, boxPaint)

        canvas.drawText(note.title.ifBlank { "未命名胶囊笔记" }.take(32), marginX + 18f, y + 28f, titlePaint)
        val tagPart = if (note.tags.isNotEmpty()) "  |  " + note.tags.joinToString(" ") { "#$it" } else ""
        canvas.drawText(
            "${level.ballName}·${level.rankTitle}  |  ${fmt.format(Date(note.updatedAt))}$tagPart",
            marginX + 18f,
            y + 50f,
            metaPaint
        )
        y += 82f

        note.blocks.forEach { block ->
            when (block.type) {
                BlockType.TEXT -> {
                    if (block.text.isNotBlank()) {
                        drawWrappedText(block.text, bodyPaint, contentWidth)
                        y += 12f
                    }
                }

                BlockType.CHECKLIST -> {
                    ensureSpace(34f)
                    drawWrappedText("■ ${block.displayName.ifBlank { "行动清单" }}", headingPaint, contentWidth)
                    y += 4f
                    block.checklistItems.forEach { item ->
                        val prefix = if (item.checked) "☑ " else "☐ "
                        drawWrappedText(prefix + item.text, bodyPaint, contentWidth - 12, marginX + 10f)
                        y += 3f
                    }
                    y += 10f
                }

                BlockType.TOGGLE, BlockType.CALLOUT -> {
                    val label = block.displayName.ifBlank { if (block.type == BlockType.CALLOUT) "关键洞察" else "折叠详情" }
                    val content = "$label\n${block.text}"
                    val layout = StaticLayout.Builder.obtain(content, 0, content.length, bodyPaint, contentWidth - 24)
                        .setLineSpacing(3f, 1f)
                        .build()
                    val boxH = layout.height + 18f
                    if (boxH < 360f) {
                        ensureSpace(boxH)
                        boxPaint.color = Color.parseColor("#FFF2E6")
                        canvas.drawRoundRect(RectF(marginX, y, pageWidth - marginX, y + boxH), 8f, 8f, boxPaint)
                        boxPaint.color = Color.parseColor("#FF6B00")
                        canvas.drawRect(marginX, y, marginX + 5f, y + boxH, boxPaint)
                        canvas.save()
                        canvas.translate(marginX + 14f, y + 9f)
                        layout.draw(canvas)
                        canvas.restore()
                        y += boxH + 10f
                    } else {
                        drawWrappedText("⚡ $content", bodyPaint, contentWidth)
                        y += 10f
                    }
                }

                BlockType.CODE -> {
                    val codeText = block.text.ifBlank { "// empty" }
                    val layout = StaticLayout.Builder.obtain(codeText, 0, codeText.length, codePaint, contentWidth - 20)
                        .setLineSpacing(2f, 1f)
                        .build()
                    val boxH = layout.height + 24f
                    if (boxH < 420f) {
                        ensureSpace(boxH)
                        boxPaint.color = Color.parseColor("#0E1525")
                        canvas.drawRoundRect(RectF(marginX, y, pageWidth - marginX, y + boxH), 8f, 8f, boxPaint)
                        canvas.save()
                        canvas.translate(marginX + 10f, y + 12f)
                        layout.draw(canvas)
                        canvas.restore()
                        y += boxH + 12f
                    } else {
                        drawWrappedText(codeText, bodyPaint, contentWidth)
                        y += 12f
                    }
                }

                BlockType.MINDMAP -> {
                    block.mindMapRoot?.let { root ->
                        val mapHeight = 250f
                        ensureSpace(mapHeight + 28f)
                        drawWrappedText("🧠 思维导图：${root.label}", headingPaint, contentWidth)
                        y += 6f
                        drawMindMapOnPdfCanvas(canvas, root, RectF(marginX, y, pageWidth - marginX, y + mapHeight))
                        y += mapHeight + 14f
                    }
                }

                BlockType.DRAWING -> {
                    if (block.drawingStrokes.isNotEmpty()) {
                        val drawH = 200f
                        ensureSpace(drawH + 26f)
                        drawWrappedText("🎨 手写涂鸦（${block.drawingStrokes.size} 笔）", headingPaint, contentWidth)
                        y += 4f
                        val rect = RectF(marginX, y, pageWidth - marginX, y + drawH)
                        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFDF7") }
                        val bd = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#142850")
                            style = Paint.Style.STROKE
                            strokeWidth = 1f
                        }
                        canvas.drawRoundRect(rect, 8f, 8f, bg)
                        canvas.drawRoundRect(rect, 8f, 8f, bd)
                        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                        }
                        block.drawingStrokes.forEach { st ->
                            if (st.points.size >= 2) {
                                sp.color = st.colorHex.toInt()
                                sp.strokeWidth = (st.width * 0.55f).coerceAtLeast(1.5f)
                                val p = Path()
                                st.points.forEachIndexed { idx, pt ->
                                    val px = rect.left + pt.x * rect.width()
                                    val py = rect.top + pt.y * rect.height()
                                    if (idx == 0) p.moveTo(px, py) else p.lineTo(px, py)
                                }
                                canvas.drawPath(p, sp)
                            }
                        }
                        y += drawH + 12f
                    }
                }

                BlockType.IMAGE -> {
                    val bmp = loadScaledBitmap(block.effectiveSource(), maxWidth = 900, maxHeight = 900)
                    if (bmp != null) {
                        val scale = minOf(contentWidth.toFloat() / bmp.width.toFloat(), 260f / bmp.height.toFloat(), 1f)
                        val drawW = bmp.width * scale
                        val drawH = bmp.height * scale
                        ensureSpace(drawH + 22f)
                        canvas.drawBitmap(bmp, null, RectF(marginX, y, marginX + drawW, y + drawH), null)
                        bmp.recycle()
                        y += drawH + 6f
                        if (block.text.isNotBlank()) {
                            drawWrappedText("图注：${block.text}", bodyPaint, contentWidth)
                        }
                        y += 10f
                    } else {
                        drawWrappedText("[图片] ${block.displayName.ifBlank { block.uri }}", bodyPaint, contentWidth)
                        y += 8f
                    }
                }

                else -> {
                    drawWrappedText(
                        "[${block.type.name}] ${block.displayName.ifBlank { block.uri }}" +
                            if (block.text.isNotBlank()) " — ${block.text}" else "",
                        bodyPaint,
                        contentWidth
                    )
                    y += 8f
                }
            }
        }

        pdf.finishPage(page)
        try {
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    private fun drawMindMapOnPdfCanvas(canvas: Canvas, root: MindMapNode, bounds: RectF) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F3EA") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#142850")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(bounds, 10f, 10f, bgPaint)
        canvas.drawRoundRect(bounds, 10f, 10f, borderPaint)

        val layout = MindMapEngine.computeLayout(root)
        val pad = 14f
        val availW = bounds.width() - pad * 2
        val availH = bounds.height() - pad * 2
        val scale = minOf(availW / layout.totalWidth.coerceAtLeast(1f), availH / layout.totalHeight.coerceAtLeast(1f), 1f)

        val byId = layout.nodes.associateBy { it.node.id }
        val branchColors = intArrayOf(
            Color.parseColor("#FF6B00"),
            Color.parseColor("#1D4ED8"),
            Color.parseColor("#00A86B"),
            Color.parseColor("#D97706"),
            Color.parseColor("#7C3AED"),
            Color.parseColor("#0096C7"),
            Color.parseColor("#D91E18")
        )

        canvas.save()
        canvas.translate(bounds.left + pad, bounds.top + pad + (availH - layout.totalHeight * scale) / 2f)
        canvas.scale(scale, scale)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        layout.nodes.forEach { item ->
            val parent = item.parentId?.let { byId[it] } ?: return@forEach
            val sx = parent.x + parent.width
            val sy = parent.y
            val ex = item.x
            val ey = item.y
            val midX = (sx + ex) / 2f
            linePaint.color = branchColors[item.node.colorIndex % branchColors.size]
            val p = Path().apply {
                moveTo(sx, sy)
                cubicTo(midX, sy, midX, ey, ex, ey)
            }
            canvas.drawPath(p, linePaint)
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val nodeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        layout.nodes.forEach { item ->
            val accent = branchColors[item.node.colorIndex % branchColors.size]
            val rect = RectF(item.x, item.y - item.height / 2f, item.x + item.width, item.y + item.height / 2f)
            fillPaint.color = if (item.depth == 0) accent else Color.WHITE
            nodeBorder.color = accent
            canvas.drawRoundRect(rect, 14f, 14f, fillPaint)
            canvas.drawRoundRect(rect, 14f, 14f, nodeBorder)

            textPaint.color = if (item.depth == 0) Color.WHITE else Color.parseColor("#181B24")
            val label = item.node.label.take(14)
            canvas.drawText(label, rect.left + 14f, rect.centerY() + 6f, textPaint)
        }

        canvas.restore()
    }

    private fun loadScaledBitmap(source: String, maxWidth: Int, maxHeight: Int): Bitmap? {
        if (source.isBlank() || source.startsWith("http://", true) || source.startsWith("https://", true)) {
            return null
        }
        return runCatching {
            fun openStream() = if (source.startsWith("content://") || source.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(source))
            } else {
                val f = File(source)
                if (f.exists()) f.inputStream() else null
            }

            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream()?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return null

            var sample = 1
            while (opts.outWidth / sample > maxWidth || opts.outHeight / sample > maxHeight) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            openStream()?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull()
    }

    private fun buildDrawingSvg(strokes: List<com.vic.note.model.DrawingStroke>): String {
        val w = 720f
        val h = 360f
        val sb = StringBuilder()
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 720 360\" style=\"width:100%;height:auto;background:#FFFDF7;border:1.5px solid #142850;border-radius:10px;\">")
        strokes.forEach { st ->
            if (st.points.isEmpty()) return@forEach
            val hex = String.format(Locale.US, "#%06X", (st.colorHex and 0xFFFFFFL))
            val sw = String.format(Locale.US, "%.1f", (st.width * 0.7f).coerceAtLeast(1.5f))
            if (st.points.size == 1) {
                val p = st.points.first()
                sb.append(
                    String.format(
                        Locale.US,
                        "<circle cx=\"%.1f\" cy=\"%.1f\" r=\"%.1f\" fill=\"%s\"/>",
                        p.x * w, p.y * h, sw.toFloat(), hex
                    )
                )
            } else {
                val pts = st.points.joinToString(" ") { pt ->
                    String.format(Locale.US, "%.1f,%.1f", pt.x * w, pt.y * h)
                }
                sb.append("<polyline fill=\"none\" stroke=\"$hex\" stroke-width=\"$sw\" stroke-linecap=\"round\" stroke-linejoin=\"round\" points=\"$pts\"/>")
            }
        }
        sb.append("</svg>")
        return sb.toString()
    }

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
