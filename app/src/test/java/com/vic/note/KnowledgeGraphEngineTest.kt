package com.vic.note

import com.vic.note.data.KnowledgeGraphEngine
import com.vic.note.data.NoteTemplateType
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.NoteBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeGraphEngineTest {

    @Test
    fun extractWikiLinksAndBacklinks_workBidirectionally() {
        val target = CapsuleNote(id = "n1", title = "赛亚人训练法")
        val referencing = CapsuleNote(
            id = "n2",
            title = "今日心得",
            blocks = listOf(
                NoteBlock(type = BlockType.TEXT, text = "今天实践了 [[赛亚人训练法]] 和 [[重力室指南]]"),
                NoteBlock(
                    type = BlockType.CHECKLIST,
                    checklistItems = listOf(ChecklistItem(text = "复习 [[赛亚人训练法]]"))
                )
            )
        )

        val links = KnowledgeGraphEngine.extractWikiLinks(referencing)
        assertEquals(listOf("赛亚人训练法", "重力室指南"), links)

        val backlinks = KnowledgeGraphEngine.findBacklinks(target, listOf(target, referencing))
        assertEquals(1, backlinks.size)
        assertEquals("n2", backlinks.first().id)
    }

    @Test
    fun extractInlineHashtags_parsesChineseAndEnglishTags() {
        val tags = KnowledgeGraphEngine.extractInlineHashtags("刚看完视频 #灵感 #Android/Compose 真不错 #灵感")
        assertEquals(listOf("灵感", "Android/Compose"), tags)
    }

    @Test
    fun buildActivityHeatmap_returnsExactDayCountAndCountsNotes() {
        val now = 1_766_784_000_000L
        val note = CapsuleNote(id = "n1", createdAt = now, updatedAt = now)
        val heatmap = KnowledgeGraphEngine.buildActivityHeatmap(listOf(note), days = 28, nowMillis = now)
        assertEquals(28, heatmap.size)
        assertEquals(1, heatmap.last().count)
    }

    @Test
    fun exportNoteAsMarkdown_includesObsidianFrontmatterAndBlocks() {
        val note = KnowledgeGraphEngine.createFromTemplate(NoteTemplateType.PROJECT)
        val md = KnowledgeGraphEngine.exportNoteAsMarkdown(note)
        assertTrue(md.contains("stars: 7"))
        assertTrue(md.contains("- [ ] P0 最小闭环验证"))
        assertTrue(md.contains("> [!NOTE] 目标与验收标准"))
        assertTrue(md.contains("```bash"))
    }

    @Test
    fun powerLevelAndVaultMediaAggregation_workCorrectly() {
        val n1 = CapsuleNote(
            id = "a",
            title = "素材集",
            starCount = 6,
            tags = listOf("龙珠", "素材"),
            blocks = listOf(
                NoteBlock(type = BlockType.IMAGE, displayName = "goku.jpg", uri = "content://1"),
                NoteBlock(type = BlockType.VIDEO, displayName = "fight.mp4", uri = "content://2"),
                NoteBlock(type = BlockType.TEXT, text = "战斗力测试")
            )
        )
        assertTrue(KnowledgeGraphEngine.calculatePowerLevel(listOf(n1)) > 500)
        assertEquals(2, KnowledgeGraphEngine.collectVaultMedia(listOf(n1)).size)
        assertEquals(1, KnowledgeGraphEngine.collectVaultMedia(listOf(n1), com.vic.note.data.VaultMediaCategory.VIDEO).size)
        assertEquals(2, KnowledgeGraphEngine.collectAllTagsWithCount(listOf(n1)).size)
    }
}
