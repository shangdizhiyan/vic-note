package com.vic.note

import com.vic.note.data.MindMapEngine
import com.vic.note.data.MindMapLayoutType
import com.vic.note.data.MindMapTheme
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.MindMapNode
import com.vic.note.model.NoteBlock
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MindMapEngineTest {

    @Test
    fun treeMutations_addEditCollapseDeleteWork() {
        var root = MindMapEngine.createDefaultRoot("七龙珠计划")
        val before = MindMapEngine.countNodes(root)
        root = MindMapEngine.addChild(root, root.id, "新增分支")
        assertEquals(before + 1, MindMapEngine.countNodes(root))

        val newChildId = root.children.last().id
        root = MindMapEngine.updateLabel(root, newChildId, "超赛分支")
        assertEquals("超赛分支", root.children.last().label)

        root = MindMapEngine.toggleCollapse(root, root.id)
        assertTrue(root.collapsed)
        val collapsedLayout = MindMapEngine.computeLayout(root)
        assertEquals(1, collapsedLayout.nodes.size)

        root = MindMapEngine.toggleCollapse(root, root.id)
        root = MindMapEngine.deleteNode(root, newChildId)
        assertEquals(before, MindMapEngine.countNodes(root))
    }

    @Test
    fun outlineConversion_roundTripsCleanly() {
        val outline = """
            # 我的知识体系
            - 笔记系统
              - 思维导图
              - PDF导出
            - 安卓开发
              - Compose
        """.trimIndent()

        val tree = MindMapEngine.fromOutlineText("默认", outline)
        assertEquals("我的知识体系", tree.label)
        assertEquals(2, tree.children.size)
        assertEquals(2, tree.children[0].children.size)

        val exported = MindMapEngine.toOutlineText(tree)
        assertTrue(exported.contains("# 我的知识体系"))
        assertTrue(exported.contains("  - PDF导出"))
    }

    @Test
    fun buildOverviewFromNote_extractsMultimodalBranches() {
        val note = CapsuleNote(
            title = "年度复盘",
            tags = listOf("成长"),
            blocks = listOf(
                NoteBlock(type = BlockType.TEXT, text = "第一条总结\n第二条总结"),
                NoteBlock(
                    type = BlockType.CHECKLIST,
                    displayName = "行动计划",
                    checklistItems = listOf(ChecklistItem(text = "坚持每天记笔记", checked = true))
                )
            )
        )
        val map = MindMapEngine.buildOverviewFromNote(note)
        assertEquals("年度复盘", map.label)
        assertTrue(map.children.size >= 3)
        val layout = MindMapEngine.computeLayout(map)
        assertTrue(layout.totalWidth > 200f && layout.totalHeight > 120f)
    }

    @Test
    fun allFourXMindLayouts_positionEveryNodeCleanly() {
        val base = MindMapEngine.createDefaultRoot("产品增长战略")
        val expectedCount = MindMapEngine.countNodes(base)

        MindMapLayoutType.entries.forEach { layoutType ->
            val configured = MindMapEngine.setLayoutType(base, layoutType)
            val result = MindMapEngine.computeLayout(configured)
            assertEquals(expectedCount, result.nodes.size)
            assertEquals(layoutType, result.layoutType)
            assertTrue(result.totalWidth > 180f)
            assertTrue(result.totalHeight > 120f)
        }

        // Balanced XMind layout must distribute primary branches to both right (+1) and left (-1) sides
        val balanced = MindMapEngine.computeLayout(MindMapEngine.setLayoutType(base, MindMapLayoutType.MIND_BALANCED))
        val depth1Sides = balanced.nodes.filter { it.depth == 1 }.map { it.side }.toSet()
        assertTrue(depth1Sides.contains(1) && depth1Sides.contains(-1))
    }

    @Test
    fun xmindOperations_addSiblingReorderBadgeAndWrapWork() {
        var root = MindMapEngine.createDefaultRoot("中心")
        val firstId = root.children[0].id
        val (afterSibling, newId) = MindMapEngine.addSibling(root, firstId, "紧跟其后的同级分支")
        root = afterSibling
        assertEquals(newId, root.children[1].id)

        // Move newly added sibling up to index 0
        root = MindMapEngine.moveNodeOrder(root, newId, -1)
        assertEquals(newId, root.children[0].id)

        // Set XMind marker badge & theme
        root = MindMapEngine.setBadge(root, newId, "🔥")
        root = MindMapEngine.setTheme(root, MindMapTheme.BUSINESS_BLUE)
        assertEquals("🔥", root.children[0].badge)
        assertEquals(MindMapTheme.BUSINESS_BLUE.name, root.themeId)

        // Long CJK label wraps cleanly into multiple mobile-friendly lines
        val lines = MindMapEngine.wrapLabel("这是一段非常长的中文思维导图节点文字用于验证手机屏幕自动换行效果", "⭐", depth = 2)
        assertTrue(lines.size in 2..3)
        assertTrue(MindMapEngine.countDescendants(root) >= 6)

        // Legacy JSON without badge/layoutType/themeId deserializes safely
        val legacy = Json { ignoreUnknownKeys = true }.decodeFromString<MindMapNode>("""{"id":"r1","label":"旧导图"}""")
        assertEquals("LOGIC_RIGHT", legacy.layoutType)
        assertEquals("RAINBOW", legacy.themeId)
        assertEquals("", legacy.badge)
    }
}
