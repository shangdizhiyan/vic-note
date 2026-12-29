package com.vic.note

import com.vic.note.data.DeepSeekAiLogic
import com.vic.note.data.DeepSeekConfig
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.DrawingPoint
import com.vic.note.model.DrawingStroke
import com.vic.note.model.NoteBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepSeekAiEngineTest {

    @Test
    fun normalizeCompletionsEndpoint_handlesDefaultAndCustomUrls() {
        assertEquals(
            "https://api.deepseek.com/chat/completions",
            DeepSeekAiLogic.normalizeCompletionsEndpoint("https://api.deepseek.com")
        )
        assertEquals(
            "https://api.deepseek.com/v1/chat/completions",
            DeepSeekAiLogic.normalizeCompletionsEndpoint("https://api.deepseek.com/v1/")
        )
        assertEquals(
            "https://proxy.example.com/v1/chat/completions",
            DeepSeekAiLogic.normalizeCompletionsEndpoint("https://proxy.example.com/v1/chat/completions")
        )
        assertEquals(
            "https://api.deepseek.com/chat/completions",
            DeepSeekAiLogic.normalizeCompletionsEndpoint("")
        )
    }

    @Test
    fun maskApiKey_hidesMiddleCharacters() {
        assertEquals("未配置", DeepSeekAiLogic.maskApiKey(""))
        assertEquals("****", DeepSeekAiLogic.maskApiKey("sk-1234"))
        assertEquals("sk-a****9z8y", DeepSeekAiLogic.maskApiKey("sk-abcdef1234569z8y"))
    }

    @Test
    fun buildRequestJson_omitsTemperatureForReasonerModel() {
        val chatJson = DeepSeekAiLogic.buildRequestJson("deepseek-chat", "sys", "hi", 0.7f)
        assertTrue(chatJson.contains("\"temperature\""))
        assertTrue(chatJson.contains("\"deepseek-chat\""))

        val r1Json = DeepSeekAiLogic.buildRequestJson("deepseek-reasoner", "sys", "hi", 0.7f)
        assertFalse(r1Json.contains("\"temperature\""))
        assertTrue(r1Json.contains("\"deepseek-reasoner\""))
    }

    @Test
    fun parseResponseJson_parsesContentAndReasoningContent() {
        val raw = """
            {
              "model": "deepseek-reasoner",
              "choices": [
                {
                  "message": {
                    "role": "assistant",
                    "reasoning_content": "先分析三个要点",
                    "content": "这是精炼后的总结。"
                  }
                }
              ]
            }
        """.trimIndent()
        val parsed = DeepSeekAiLogic.parseResponseJson(raw, "deepseek-reasoner", 420L).getOrThrow()
        assertEquals("这是精炼后的总结。", parsed.content)
        assertEquals("先分析三个要点", parsed.reasoningContent)
        assertEquals("deepseek-reasoner", parsed.modelUsed)
        assertEquals(420L, parsed.elapsedMs)
    }

    @Test
    fun extractChecklistAndMindMapFromAiOutput_workCleanly() {
        val items = DeepSeekAiLogic.extractChecklistItems(
            "1. 完成接口联调\n- [ ] 测试暗黑模式\n* 输出发布日志"
        )
        assertEquals(3, items.size)
        assertEquals("完成接口联调", items[0].text)
        assertEquals("测试暗黑模式", items[1].text)
        assertEquals("输出发布日志", items[2].text)

        val mindMap = DeepSeekAiLogic.extractMindMapRoot(
            "默认标题",
            "```markdown\n# 产品增长\n- 获客\n  - 社媒\n- 留存\n```"
        )
        assertEquals("产品增长", mindMap.label)
        assertEquals(2, mindMap.children.size)
    }

    @Test
    fun buildNoteContext_serializesTitleBlocksAndChecklist() {
        val note = CapsuleNote(
            title = "Q1 计划",
            category = "工作",
            tags = listOf("战略"),
            blocks = listOf(
                NoteBlock(type = BlockType.TEXT, text = "聚焦高价值客户"),
                NoteBlock(
                    type = BlockType.CHECKLIST,
                    displayName = "执行项",
                    checklistItems = listOf(ChecklistItem(text = "联系工厂", checked = true))
                )
            )
        )
        val ctx = DeepSeekAiLogic.buildNoteContext(note)
        assertTrue(ctx.contains("Q1 计划"))
        assertTrue(ctx.contains("聚焦高价值客户"))
        assertTrue(ctx.contains("[已完成] 联系工厂"))
        assertEquals("deepseek-flash", DeepSeekConfig().model)
        assertFalse(DeepSeekConfig().isConfigured)
        assertTrue(DeepSeekConfig(apiKey = "sk-test").isConfigured)
    }

    @Test
    fun multimodalVisionPayload_buildsImageUrlArrayAndAutoRoutesToFlash() {
        val payload = DeepSeekAiLogic.buildRequestJson(
            model = "deepseek-chat",
            systemPrompt = "sys",
            userPrompt = "看看这张图",
            temperature = 0.7f,
            imageUrls = listOf("data:image/jpeg;base64,AAA", "https://example.com/a.jpg")
        )
        // Auto-routed to deepseek-flash when images are attached on text-only DeepSeek presets
        assertTrue(payload.contains("\"deepseek-flash\""))
        assertTrue(payload.contains("\"type\":\"image_url\""))
        assertTrue(payload.contains("data:image/jpeg;base64,AAA"))
        assertTrue(payload.contains("https://example.com/a.jpg"))

        // Custom vision model is preserved as-is
        assertEquals("my-custom-vl", DeepSeekAiLogic.resolveEffectiveModel("my-custom-vl", hasImages = true))
        assertEquals("deepseek-reasoner", DeepSeekAiLogic.resolveEffectiveModel("deepseek-reasoner", hasImages = false))
    }

    @Test
    fun countVisualBlocks_countsImagesAndNonEmptyDrawings() {
        val note = CapsuleNote(
            blocks = listOf(
                NoteBlock(type = BlockType.TEXT, text = "hello"),
                NoteBlock(type = BlockType.IMAGE, uri = "content://img1"),
                NoteBlock(type = BlockType.DRAWING, drawingStrokes = emptyList()),
                NoteBlock(
                    type = BlockType.DRAWING,
                    drawingStrokes = listOf(DrawingStroke(points = listOf(DrawingPoint(0.1f, 0.2f))))
                )
            )
        )
        assertEquals(2, DeepSeekAiLogic.countVisualBlocks(note))
    }
}
