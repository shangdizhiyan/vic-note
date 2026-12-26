package com.vic.note

import com.vic.note.data.MediaClassifier
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.NoteBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaClassifierTest {

    @Test
    fun classifyLocalFile_identifiesAllSupportedTypes() {
        assertEquals(BlockType.IMAGE, MediaClassifier.classifyLocalFile("goku.png", "image/png"))
        assertEquals(BlockType.AUDIO, MediaClassifier.classifyLocalFile("voice.mp3", "audio/mpeg"))
        assertEquals(BlockType.VIDEO, MediaClassifier.classifyLocalFile("clip.mp4", "video/mp4"))
        assertEquals(BlockType.LOCAL_TEXT_FILE, MediaClassifier.classifyLocalFile("notes.md", "text/markdown"))
        assertEquals(BlockType.LOCAL_TEXT_FILE, MediaClassifier.classifyLocalFile("script.py", "application/octet-stream"))
        assertEquals(BlockType.LOCAL_FILE, MediaClassifier.classifyLocalFile("archive.zip", "application/zip"))
    }

    @Test
    fun classifyUrl_normalizesAndDetectsDirectMedia() {
        assertEquals("https://example.com/pic.webp", MediaClassifier.normalizeUrl("example.com/pic.webp"))
        assertEquals(BlockType.IMAGE, MediaClassifier.classifyUrl("https://cdn.example.com/a.jpg?w=800"))
        assertEquals(BlockType.AUDIO, MediaClassifier.classifyUrl("https://cdn.example.com/bgm.mp3"))
        assertEquals(BlockType.VIDEO, MediaClassifier.classifyUrl("https://cdn.example.com/stream.m3u8"))
        assertEquals(BlockType.WEB_RESOURCE, MediaClassifier.classifyUrl("https://github.com/shangdizhiyan/vic-note"))
    }

    @Test
    fun extractHtmlTitle_decodesEntitiesAndTrims() {
        val html = "<html><head><title>  Vic &amp; Dragon Ball &lt;Note&gt;  </title></head></html>"
        assertEquals("Vic & Dragon Ball <Note>", MediaClassifier.extractHtmlTitle(html))
    }

    @Test
    fun formatFileSize_formatsHumanReadable() {
        assertEquals("512 B", MediaClassifier.formatFileSize(512))
        assertEquals("2.0 KB", MediaClassifier.formatFileSize(2048))
        assertEquals("1.5 MB", MediaClassifier.formatFileSize((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun matchesQuery_filtersByStarAndBlockMetadata() {
        val note = CapsuleNote(
            title = "训练日志",
            starCount = 7,
            tags = listOf("赛亚人"),
            blocks = listOf(
                NoteBlock(type = BlockType.LOCAL_TEXT_FILE, displayName = "plan.md"),
                NoteBlock(type = BlockType.WEB_RESOURCE, uri = "https://example.com/manual.pdf")
            )
        )
        assertTrue(MediaClassifier.matchesQuery(note, "plan.md", 7))
        assertTrue(MediaClassifier.matchesQuery(note, "manual.pdf", null))
        assertFalse(MediaClassifier.matchesQuery(note, "plan.md", 4))
        assertFalse(MediaClassifier.matchesQuery(note, "不存在的关键词", 7))
    }
}
