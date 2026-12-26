package com.vic.note.data

import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.MindMapNode

data class PositionedMindNode(
    val node: MindMapNode,
    val parentId: String?,
    val depth: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class MindMapLayoutResult(
    val nodes: List<PositionedMindNode>,
    val totalWidth: Float,
    val totalHeight: Float
)

object MindMapEngine {

    private const val HORIZONTAL_GAP = 72f
    private const val VERTICAL_GAP = 26f
    private const val NODE_HEIGHT = 50f
    private const val MIN_NODE_WIDTH = 128f
    private const val MAX_NODE_WIDTH = 260f

    fun createDefaultRoot(title: String = "核心主题"): MindMapNode = MindMapNode(
        label = title.ifBlank { "核心主题" },
        colorIndex = 0,
        children = listOf(
            MindMapNode(
                label = "关键方向 1",
                colorIndex = 1,
                children = listOf(MindMapNode(label = "细化要点 A", colorIndex = 1))
            ),
            MindMapNode(
                label = "关键方向 2",
                colorIndex = 2,
                children = listOf(MindMapNode(label = "行动步骤 B", colorIndex = 2))
            ),
            MindMapNode(label = "灵感分支 3", colorIndex = 3)
        )
    )

    fun estimateNodeWidth(label: String): Float {
        val len = label.length.coerceAtLeast(2)
        return (56f + len * 14f).coerceIn(MIN_NODE_WIDTH, MAX_NODE_WIDTH)
    }

    fun computeLayout(root: MindMapNode): MindMapLayoutResult {
        val positioned = ArrayList<PositionedMindNode>()
        val subtreeHeights = HashMap<String, Float>()

        fun measureHeight(node: MindMapNode): Float {
            if (node.collapsed || node.children.isEmpty()) {
                subtreeHeights[node.id] = NODE_HEIGHT
                return NODE_HEIGHT
            }
            var sum = 0f
            node.children.forEachIndexed { idx, child ->
                if (idx > 0) sum += VERTICAL_GAP
                sum += measureHeight(child)
            }
            val finalH = maxOf(NODE_HEIGHT, sum)
            subtreeHeights[node.id] = finalH
            return finalH
        }

        val totalHeight = measureHeight(root) + 80f
        var maxRight = 0f

        fun place(node: MindMapNode, parentId: String?, depth: Int, x: Float, topY: Float) {
            val w = estimateNodeWidth(node.label)
            val blockH = subtreeHeights[node.id] ?: NODE_HEIGHT
            val centerY = topY + blockH / 2f
            positioned.add(
                PositionedMindNode(
                    node = node,
                    parentId = parentId,
                    depth = depth,
                    x = x,
                    y = centerY,
                    width = w,
                    height = NODE_HEIGHT
                )
            )
            maxRight = maxOf(maxRight, x + w)

            if (!node.collapsed && node.children.isNotEmpty()) {
                var childTop = topY
                val childX = x + w + HORIZONTAL_GAP
                node.children.forEach { child ->
                    val ch = subtreeHeights[child.id] ?: NODE_HEIGHT
                    place(child, node.id, depth + 1, childX, childTop)
                    childTop += ch + VERTICAL_GAP
                }
            }
        }

        place(root, null, 0, 40f, 40f)
        return MindMapLayoutResult(
            nodes = positioned,
            totalWidth = maxRight + 60f,
            totalHeight = totalHeight
        )
    }

    fun addChild(root: MindMapNode, parentId: String, label: String): MindMapNode {
        val clean = label.trim().ifEmpty { "新节点" }
        if (root.id == parentId) {
            val nextColor = if (root.colorIndex == 0) (root.children.size % 6) + 1 else root.colorIndex
            val child = MindMapNode(label = clean, colorIndex = nextColor)
            return root.copy(collapsed = false, children = root.children + child)
        }
        return root.copy(children = root.children.map { addChild(it, parentId, clean) })
    }

    fun updateLabel(root: MindMapNode, nodeId: String, newLabel: String): MindMapNode {
        if (root.id == nodeId) {
            return root.copy(label = newLabel.trim().ifEmpty { root.label })
        }
        return root.copy(children = root.children.map { updateLabel(it, nodeId, newLabel) })
    }

    fun toggleCollapse(root: MindMapNode, nodeId: String): MindMapNode {
        if (root.id == nodeId) {
            return root.copy(collapsed = !root.collapsed)
        }
        return root.copy(children = root.children.map { toggleCollapse(it, nodeId) })
    }

    fun cycleColor(root: MindMapNode, nodeId: String): MindMapNode {
        if (root.id == nodeId) {
            return root.copy(colorIndex = (root.colorIndex + 1) % 7)
        }
        return root.copy(children = root.children.map { cycleColor(it, nodeId) })
    }

    fun deleteNode(root: MindMapNode, nodeId: String): MindMapNode {
        if (root.id == nodeId) return root // Never delete root
        return root.copy(
            children = root.children
                .filterNot { it.id == nodeId }
                .map { deleteNode(it, nodeId) }
        )
    }

    fun countNodes(root: MindMapNode): Int = 1 + root.children.sumOf { countNodes(it) }

    fun toOutlineText(root: MindMapNode): String {
        val sb = StringBuilder()
        fun walk(node: MindMapNode, depth: Int) {
            if (depth == 0) {
                sb.appendLine("# ${node.label}")
            } else {
                sb.append("  ".repeat(depth - 1))
                sb.appendLine("- ${node.label}")
            }
            node.children.forEach { walk(it, depth + 1) }
        }
        walk(root, 0)
        return sb.toString().trimEnd()
    }

    /**
     * Parses indented bullet lists or Markdown headings into a structured MindMap tree.
     */
    fun fromOutlineText(fallbackTitle: String, rawText: String): MindMapNode {
        val lines = rawText.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return createDefaultRoot(fallbackTitle)

        data class Draft(val label: String, val level: Int, val children: MutableList<Draft> = mutableListOf())

        var rootLabel = fallbackTitle.ifBlank { "中心主题" }
        val topDrafts = mutableListOf<Draft>()
        val stack = ArrayDeque<Draft>()

        lines.forEachIndexed { idx, line ->
            val trimmed = line.trim()
            val headingMatch = Regex("^(#{1,6})\\s+(.*)$").find(trimmed)
            val level: Int
            val text: String
            if (headingMatch != null) {
                level = headingMatch.groupValues[1].length
                text = headingMatch.groupValues[2].trim()
            } else {
                var leadingSpaces = 0
                for (ch in line) {
                    if (ch == ' ') leadingSpaces += 1
                    else if (ch == '\t') leadingSpaces += 2
                    else break
                }
                level = 2 + leadingSpaces / 2
                text = trimmed.removePrefix("- ").removePrefix("* ").removePrefix("• ").trim()
            }

            if (text.isEmpty()) return@forEachIndexed
            if (idx == 0 && level == 1) {
                rootLabel = text
                return@forEachIndexed
            }

            val draft = Draft(label = text, level = level)
            while (stack.isNotEmpty() && stack.last().level >= level) {
                stack.removeLast()
            }
            if (stack.isEmpty()) {
                topDrafts.add(draft)
            } else {
                stack.last().children.add(draft)
            }
            stack.addLast(draft)
        }

        fun toNode(draft: Draft, colorIdx: Int): MindMapNode = MindMapNode(
            label = draft.label,
            colorIndex = colorIdx,
            children = draft.children.map { toNode(it, colorIdx) }
        )

        return MindMapNode(
            label = rootLabel,
            colorIndex = 0,
            children = topDrafts.mapIndexed { i, d -> toNode(d, (i % 6) + 1) }
        )
    }

    /**
     * One-tap panoramic MindMap auto-generated from any multimodal CapsuleNote!
     */
    fun buildOverviewFromNote(note: CapsuleNote): MindMapNode {
        val branches = mutableListOf<MindMapNode>()
        var colorCursor = 1

        if (note.tags.isNotEmpty()) {
            branches.add(
                MindMapNode(
                    label = "标签体系",
                    colorIndex = colorCursor++,
                    children = note.tags.map { MindMapNode(label = "#$it", colorIndex = 1) }
                )
            )
        }

        note.blocks.forEachIndexed { idx, block ->
            val c = (colorCursor++ % 6) + 1
            when (block.type) {
                BlockType.TEXT -> {
                    val lines = block.text.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(8)
                    if (lines.isNotEmpty()) {
                        branches.add(
                            MindMapNode(
                                label = "要点 ${idx + 1}",
                                colorIndex = c,
                                children = lines.map { MindMapNode(label = it.take(36), colorIndex = c) }
                            )
                        )
                    }
                }
                BlockType.CHECKLIST -> {
                    if (block.checklistItems.isNotEmpty()) {
                        branches.add(
                            MindMapNode(
                                label = block.displayName.ifBlank { "行动清单" },
                                colorIndex = c,
                                children = block.checklistItems.map { item ->
                                    val prefix = if (item.checked) "✓ " else "○ "
                                    MindMapNode(label = (prefix + item.text).take(36), colorIndex = c)
                                }
                            )
                        )
                    }
                }
                BlockType.CALLOUT, BlockType.TOGGLE -> {
                    branches.add(
                        MindMapNode(
                            label = block.displayName.ifBlank { "核心洞察" }.take(28),
                            colorIndex = c,
                            children = block.text.lines()
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .take(5)
                                .map { MindMapNode(label = it.take(36), colorIndex = c) }
                        )
                    )
                }
                BlockType.CODE -> {
                    branches.add(
                        MindMapNode(
                            label = "代码：${block.displayName.ifBlank { "snippet" }}",
                            colorIndex = c
                        )
                    )
                }
                BlockType.MINDMAP -> {
                    block.mindMapRoot?.let { sub ->
                        branches.add(sub.copy(colorIndex = c))
                    }
                }
                BlockType.DRAWING -> {
                    branches.add(MindMapNode(label = "🎨 手写涂鸦 (${block.drawingStrokes.size}笔)", colorIndex = c))
                }
                BlockType.IMAGE, BlockType.AUDIO, BlockType.VIDEO,
                BlockType.LOCAL_TEXT_FILE, BlockType.LOCAL_FILE, BlockType.WEB_RESOURCE -> {
                    val label = block.displayName.ifBlank { block.uri.take(28) }.ifBlank { block.type.name }
                    branches.add(MindMapNode(label = "[${block.type.name}] $label".take(36), colorIndex = c))
                }
            }
        }

        return MindMapNode(
            label = note.title.ifBlank { "未命名胶囊" },
            colorIndex = 0,
            children = branches.ifEmpty { createDefaultRoot(note.title).children }
        )
    }
}
