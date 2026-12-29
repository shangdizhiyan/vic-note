package com.vic.note.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.NoteBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class InspectedWebResource(
    val normalizedUrl: String,
    val detectedType: BlockType,
    val title: String,
    val mimeType: String,
    val contentLength: Long,
    val previewSnippet: String
)

data class ResolvedLocalFile(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val blockType: BlockType,
    val textSnippet: String
)

class CapsuleRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val noteLocks = ConcurrentHashMap<String, Mutex>()

    private fun lockFor(noteId: String): Mutex =
        noteLocks.computeIfAbsent(noteId) { Mutex() }

    private val capsulesRoot: File
        get() = File(context.filesDir, "capsules").apply { mkdirs() }

    private fun noteDir(noteId: String): File =
        File(capsulesRoot, noteId).apply { mkdirs() }

    private fun noteFile(noteId: String): File =
        File(noteDir(noteId), "note.json")

    private fun mediaDir(noteId: String): File =
        File(noteDir(noteId), "media").apply { mkdirs() }

    suspend fun loadAllNotes(): List<CapsuleNote> = withContext(Dispatchers.IO) {
        val dirs = capsulesRoot.listFiles()?.filter { it.isDirectory }.orEmpty()
        val notes = dirs.mapNotNull { dir ->
            val f = File(dir, "note.json")
            if (!f.exists()) return@mapNotNull null
            runCatching { json.decodeFromString<CapsuleNote>(f.readText(StandardCharsets.UTF_8)) }.getOrNull()
        }
        if (notes.isEmpty()) {
            val welcome = createWelcomeNote()
            saveNote(welcome)
            listOf(welcome)
        } else {
            notes.sortedWith(compareByDescending<CapsuleNote> { it.pinned }.thenByDescending { it.updatedAt })
        }
    }

    fun loadAllNotesBlocking(): List<CapsuleNote> {
        val dirs = capsulesRoot.listFiles()?.filter { it.isDirectory }.orEmpty()
        return dirs.mapNotNull { dir ->
            val f = File(dir, "note.json")
            if (!f.exists()) return@mapNotNull null
            runCatching { json.decodeFromString<CapsuleNote>(f.readText(StandardCharsets.UTF_8)) }.getOrNull()
        }
    }

    suspend fun saveNote(note: CapsuleNote) = withContext(Dispatchers.IO) {
        lockFor(note.id).withLock {
            val target = noteFile(note.id)
            val encoded = json.encodeToString(note)
            val tmp = File(target.parentFile, "note.${UUID.randomUUID().toString().take(8)}.tmp")
            try {
                tmp.writeText(encoded, StandardCharsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText(encoded, StandardCharsets.UTF_8)
                }
            } finally {
                if (tmp.exists()) tmp.delete()
            }
        }
    }

    suspend fun deleteNote(noteId: String) = withContext(Dispatchers.IO) {
        lockFor(noteId).withLock {
            File(capsulesRoot, noteId).deleteRecursively()
        }
        noteLocks.remove(noteId)
    }

    suspend fun deleteOrphanCachedFile(localCachedPath: String) = withContext(Dispatchers.IO) {
        if (localCachedPath.isBlank()) return@withContext
        runCatching {
            val file = File(localCachedPath)
            val canonicalRoot = capsulesRoot.canonicalPath
            if (file.exists() && file.isFile && file.canonicalPath.startsWith(canonicalRoot)) {
                file.delete()
            }
        }
    }

    suspend fun resolveLocalUri(uri: Uri): ResolvedLocalFile = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "未命名文件"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        val mime = context.contentResolver.getType(uri)
            ?: MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(MediaClassifier.extractExtension(name))
            ?: "application/octet-stream"

        val type = MediaClassifier.classifyLocalFile(name, mime)
        val snippet = if (type == BlockType.LOCAL_TEXT_FILE) {
            readTextPreview(uri.toString(), maxChars = 600)
        } else {
            ""
        }

        ResolvedLocalFile(
            uriString = uri.toString(),
            displayName = name,
            mimeType = mime,
            fileSizeBytes = size,
            blockType = type,
            textSnippet = snippet
        )
    }

    suspend fun readTextPreview(source: String, maxChars: Int = 12000): String = withContext(Dispatchers.IO) {
        if (source.isBlank()) return@withContext ""
        runCatching {
            val stream = if (source.startsWith("content://") || source.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(source))
            } else {
                val f = File(source)
                if (f.exists()) f.inputStream() else null
            } ?: return@withContext ""

            stream.use { input ->
                InputStreamReader(input, StandardCharsets.UTF_8).use { reader ->
                    val buf = CharArray(2048)
                    val sb = StringBuilder()
                    var remaining = maxChars
                    while (remaining > 0) {
                        val read = reader.read(buf, 0, minOf(buf.size, remaining))
                        if (read <= 0) break
                        sb.append(buf, 0, read)
                        remaining -= read
                    }
                    if (remaining == 0) {
                        sb.append("\n\n...（文件较长，已截断预览，可点击外部打开查看全文）")
                    }
                    sb.toString()
                }
            }
        }.getOrElse { "无法读取文本内容：${it.localizedMessage ?: "权限已失效"}" }
    }

    suspend fun copyUriToCapsule(noteId: String, sourceUri: String, displayName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = sanitizeFilename(displayName.ifBlank { "capsule_file" })
                val dest = File(mediaDir(noteId), "${UUID.randomUUID().toString().take(8)}_$safeName")
                val input = context.contentResolver.openInputStream(Uri.parse(sourceUri))
                    ?: error("无法读取原文件流")
                input.use { src ->
                    dest.outputStream().use { dst ->
                        src.copyTo(dst)
                    }
                }
                dest.absolutePath
            }
        }

    suspend fun inspectWebUrl(rawUrl: String): InspectedWebResource = withContext(Dispatchers.IO) {
        val normalized = MediaClassifier.normalizeUrl(rawUrl)
        val fallbackName = normalized
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('/')
            .ifBlank { Uri.parse(normalized).host ?: normalized }

        val initialType = MediaClassifier.classifyUrl(normalized)
        if (initialType != BlockType.WEB_RESOURCE) {
            return@withContext InspectedWebResource(
                normalizedUrl = normalized,
                detectedType = initialType,
                title = fallbackName,
                mimeType = "",
                contentLength = 0L,
                previewSnippet = normalized
            )
        }

        runCatching {
            val req = Request.Builder()
                .url(normalized)
                .header("User-Agent", "VicNote/0.1 (Android)")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val contentType = resp.header("Content-Type").orEmpty()
                val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: 0L
                val detected = MediaClassifier.classifyUrl(normalized, contentType)

                var title = fallbackName
                var snippet = normalized
                if (detected == BlockType.WEB_RESOURCE && resp.isSuccessful) {
                    val bodyBytes = resp.body?.source()?.let { source ->
                        source.request(65_536)
                        source.buffer.clone().readByteArray(minOf(source.buffer.size, 65_536))
                    }
                    if (bodyBytes != null) {
                        val textSample = String(bodyBytes, StandardCharsets.UTF_8)
                        if (contentType.contains("text/html", ignoreCase = true)) {
                            MediaClassifier.extractHtmlTitle(textSample)?.let { title = it }
                        } else if (MediaClassifier.isTextLikeMimeOrExt(normalized, contentType)) {
                            snippet = textSample.take(500)
                        }
                    }
                }

                InspectedWebResource(
                    normalizedUrl = normalized,
                    detectedType = detected,
                    title = title,
                    mimeType = contentType.substringBefore(';').trim(),
                    contentLength = contentLength,
                    previewSnippet = snippet
                )
            }
        }.getOrElse {
            InspectedWebResource(
                normalizedUrl = normalized,
                detectedType = initialType,
                title = fallbackName,
                mimeType = "",
                contentLength = 0L,
                previewSnippet = normalized
            )
        }
    }

    suspend fun downloadWebResourceToCapsule(
        noteId: String,
        url: String,
        fallbackName: String
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = MediaClassifier.normalizeUrl(url)
            val req = Request.Builder()
                .url(normalized)
                .header("User-Agent", "VicNote/0.1 (Android)")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("下载失败：HTTP ${resp.code}")
                val body = resp.body ?: error("响应内容为空")
                val safeName = sanitizeFilename(fallbackName.ifBlank { "web_file" })
                val dest = File(mediaDir(noteId), "${UUID.randomUUID().toString().take(8)}_$safeName")
                body.byteStream().use { src ->
                    dest.outputStream().use { dst ->
                        src.copyTo(dst)
                    }
                }
                dest.absolutePath to dest.length()
            }
        }
    }

    fun openExternal(block: NoteBlock): Result<Unit> = runCatching {
        val intent = if (block.localCachedPath.isNotBlank()) {
            val file = File(block.localCachedPath)
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val mime = block.mimeType.ifBlank {
                MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(MediaClassifier.extractExtension(file.name))
                    ?: "*/*"
            }
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else if (block.isRemote) {
            Intent(Intent.ACTION_VIEW, Uri.parse(MediaClassifier.normalizeUrl(block.uri))).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            val uri = Uri.parse(block.uri)
            val mime = block.mimeType.ifBlank { "*/*" }
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(Intent.createChooser(intent, "选择打开方式").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun shareMarkdownExport(note: CapsuleNote): Result<Unit> = runCatching {
        val md = KnowledgeGraphEngine.exportNoteAsMarkdown(note)
        val safeTitle = sanitizeFilename(note.title.ifBlank { "VicNote_${note.id.take(6)}" })
        val outFile = File(context.cacheDir, "$safeTitle.md")
        outFile.writeText(md, StandardCharsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, note.title.ifBlank { "Vic Note 导出" })
            putExtra(Intent.EXTRA_TEXT, md)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "导出 Markdown 笔记").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    private fun sanitizeFilename(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").take(80)

    private fun createWelcomeNote(): CapsuleNote = CapsuleNote(
        title = "欢迎来到 Vic Note · 万能胶囊指南",
        starCount = 4,
        tags = listOf("万能胶囊", "使用指南", "四星球"),
        pinned = true,
        blocks = listOf(
            NoteBlock(
                type = BlockType.CALLOUT,
                displayName = "融合 Obsidian + Notion + Flomo 三大精华",
                text = "把文字、待办、折叠块、代码块、本地任意文本/图片/音视频/附件以及网络文件统统装进同一颗胶囊！"
            ),
            NoteBlock(
                type = BlockType.TEXT,
                text = "• 【Flomo 闪电捕捉】首页顶部直接发闪念（自动识别 #标签），还支持其他 App 系统分享直达 Vic Note\n" +
                    "• 【Obsidian 双链与导出】正文写 [[新胶囊标题]] 自动生成可点击跳转链接，底部自动展示反向链接，支持一键导出标准 .md\n" +
                    "• 【Notion 万能块与模板】11 种内容块自由混排，支持每日修炼/深度拆解/项目作战室模板\n" +
                    "• 【全能多媒体】本地文本直接展开读，音视频原位播放，外链与网络文件可一键离线收入胶囊"
            ),
            NoteBlock(
                type = BlockType.CHECKLIST,
                displayName = "快速上手任务",
                checklistItems = listOf(
                    com.vic.note.model.ChecklistItem(text = "在首页顶部试发一条带 #灵感 标签的闪电胶囊"),
                    com.vic.note.model.ChecklistItem(text = "点击下方的 [[我的第一颗龙珠]] 体验双向链接自动建页"),
                    com.vic.note.model.ChecklistItem(text = "点击底部栏装入一张图片、一段音频或一个网络链接")
                )
            )
        )
    )
}
