package com.vic.note

import com.vic.note.data.MindMapEngine
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.NoteBlock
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
}
