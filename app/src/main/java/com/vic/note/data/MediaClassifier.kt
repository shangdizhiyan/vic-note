package com.vic.note.data

import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import java.util.Locale

object MediaClassifier {

    private val imageExtensions = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif"
    )

    private val audioExtensions = setOf(
        "mp3", "wav", "m4a", "aac", "ogg", "opus", "flac", "amr", "wma"
    )

    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v", "ts", "m3u8"
    )

    private val textExtensions = setOf(
        "txt", "md", "markdown", "json", "xml", "yaml", "yml", "csv", "tsv", "log",
        "kt", "kts", "java", "py", "js", "jsx", "ts", "tsx", "html", "htm", "css",
        "scss", "sh", "bash", "zsh", "sql", "ini", "toml", "conf", "cfg", "properties",
        "gradle", "c", "cpp", "cc", "h", "hpp", "rs", "go", "rb", "php", "swift", "dart",
        "bat", "ps1", "gitignore", "env", "srt", "vtt", "lrc"
    )

    fun extractExtension(nameOrUrl: String): String {
        val clean = nameOrUrl
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('/')
            .substringAfterLast('\\')
        val dot = clean.lastIndexOf('.')
        if (dot <= 0 || dot == clean.length - 1) return ""
        return clean.substring(dot + 1).lowercase(Locale.ROOT)
    }

    fun classifyLocalFile(displayName: String, mimeType: String?): BlockType {
        val mime = mimeType?.lowercase(Locale.ROOT).orEmpty()
        val ext = extractExtension(displayName)

        if (mime.startsWith("image/") || ext in imageExtensions) return BlockType.IMAGE
        if (mime.startsWith("audio/") || ext in audioExtensions) return BlockType.AUDIO
        if (mime.startsWith("video/") || ext in videoExtensions) return BlockType.VIDEO
        if (mime.startsWith("text/") ||
            mime == "application/json" ||
            mime == "application/xml" ||
            mime == "application/javascript" ||
            mime == "application/x-yaml" ||
            ext in textExtensions
        ) {
            return BlockType.LOCAL_TEXT_FILE
        }
        return BlockType.LOCAL_FILE
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun classifyUrl(rawUrl: String, contentType: String? = null): BlockType {
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val ext = extractExtension(rawUrl)

        if (mime.startsWith("image/") || ext in imageExtensions) return BlockType.IMAGE
        if (mime.startsWith("audio/") || ext in audioExtensions) return BlockType.AUDIO
        if (mime.startsWith("video/") ||
            mime == "application/vnd.apple.mpegurl" ||
            mime == "application/x-mpegurl" ||
            ext in videoExtensions
        ) {
            return BlockType.VIDEO
        }
        return BlockType.WEB_RESOURCE
    }

    fun isTextLikeMimeOrExt(nameOrUrl: String, contentType: String?): Boolean {
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val ext = extractExtension(nameOrUrl)
        return (mime.startsWith("text/") && mime != "text/html") ||
            mime == "application/json" ||
            mime == "application/xml" ||
            ext in textExtensions
    }

    fun extractHtmlTitle(html: String): String? {
        val regex = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val match = regex.find(html) ?: return null
        val cleaned = match.groupValues[1]
            .replace(Regex("\\s+"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .trim()
        return cleaned.takeIf { it.isNotEmpty() }?.take(120)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun matchesQuery(note: CapsuleNote, query: String, starFilter: Int?): Boolean {
        if (note.isTrashed) return false
        if (starFilter != null && note.starCount != starFilter) return false
        val q = query.trim()
        if (q.isEmpty()) return true
        if (note.title.contains(q, ignoreCase = true)) return true
        // Privacy shield: never leak body text, tags or attachments of PIN-locked notes in search
        if (note.locked) return false
        if (note.tags.any { it.contains(q, ignoreCase = true) }) return true
        return note.blocks.any { block ->
            block.text.contains(q, ignoreCase = true) ||
                block.displayName.contains(q, ignoreCase = true) ||
                block.uri.contains(q, ignoreCase = true) ||
                block.previewSnippet.contains(q, ignoreCase = true) ||
                block.checklistItems.any { it.text.contains(q, ignoreCase = true) } ||
                (block.mindMapRoot != null && MindMapEngine.toOutlineText(block.mindMapRoot).contains(q, ignoreCase = true))
        }
    }
}
