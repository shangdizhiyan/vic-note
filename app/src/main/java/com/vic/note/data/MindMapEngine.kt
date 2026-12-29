package com.vic.note.data

import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.MindMapNode

enum class MindMapLayoutType(val label: String, val shortLabel: String) {
    LOGIC_RIGHT("右向逻辑图（竖屏推荐）", "右向逻辑"),
    MIND_BALANCED("XMind 左右发散导图", "左右发散"),
    ORG_DOWN("向下组织架构图", "组织架构"),
    LOGIC_LEFT("左向逻辑图", "左向逻辑");

    companion object {
        fun fromName(name: String?): MindMapLayoutType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: LOGIC_RIGHT
    }
}

enum class MindMapTheme(
    val label: String,
    val canvasLightHex: Long,
    val canvasDarkHex: Long,
    val rootFillHex: Long,
    val branchColorsHex: List<Long>
) {
    RAINBOW(
        label = "经典彩虹",
        canvasLightHex = 0xFFFAF8F4,
        canvasDarkHex = 0xFF111317,
        rootFillHex = 0xFF1F2937,
        branchColorsHex = listOf(
            0xFFE06319, // Sunset Orange
            0xFF2563EB, // Royal Blue
            0xFF16A34A, // Emerald
            0xFFD97706, // Amber
            0xFF7C3AED, // Violet
            0xFF0891B2, // Cyan
            0xFFDC2626  // Crimson
        )
    ),
    PAPER_INK(
        label = "极简纸墨",
        canvasLightHex = 0xFFFAF8F4,
        canvasDarkHex = 0xFF121316,
        rootFillHex = 0xFF1C1917,
        branchColorsHex = listOf(
            0xFF44403C,
            0xFF57534E,
            0xFF334155,
            0xFF475569,
            0xFF52525B,
            0xFF3F3F46,
            0xFF6B7280
        )
    ),
    BUSINESS_BLUE(
        label = "商务深蓝",
        canvasLightHex = 0xFFF4F7FB,
        canvasDarkHex = 0xFF0E1525,
        rootFillHex = 0xFF142850,
        branchColorsHex = listOf(
            0xFF1D4ED8,
            0xFF0284C7,
            0xFF0F766E,
            0xFF4338CA,
            0xFF0369A1,
            0xFF2563EB,
            0xFF334155
        )
    ),
    WARM_AMBER(
        label = "暖阳琥珀",
        canvasLightHex = 0xFFFFFAF2,
        canvasDarkHex = 0xFF1A1512,
        rootFillHex = 0xFFC2410C,
        branchColorsHex = listOf(
            0xFFEA580C,
            0xFFD97706,
            0xFFB45309,
            0xFFDC2626,
            0xFFCA8A04,
            0xFF9A3412,
            0xFF0D9488
        )
    );

    companion object {
        fun fromId(id: String?): MindMapTheme =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) } ?: RAINBOW
    }
}

val MindMapMarkerPresets: List<Pair<String, String>> = listOf(
    "" to "无标记",
    "🔥" to "重点",
    "⭐" to "核心",
    "✅" to "完成",
    "⚠️" to "风险",
    "💡" to "灵感",
    "①" to "P1",
    "②" to "P2",
    "③" to "P3"
)

data class PositionedMindNode(
    val node: MindMapNode,
    val parentId: String?,
    val depth: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val side: Int = 1, // +1 right, -1 left, 0 center/org-down
    val lines: List<String> = listOf(node.label)
)

data class MindMapLayoutResult(
    val nodes: List<PositionedMindNode>,
    val totalWidth: Float,
    val totalHeight: Float,
    val layoutType: MindMapLayoutType = MindMapLayoutType.LOGIC_RIGHT
)

object MindMapEngine {

    private const val H_GAP_ROOT = 76f
    private const val H_GAP_SUB = 54f
    private const val V_GAP_BRANCH = 22f
    private const val V_GAP_LEAF = 14f
    private const val ORG_H_GAP = 26f
    private const val ORG_V_GAP = 62f

    fun createDefaultRoot(title: String = "核心主题"): MindMapNode = MindMapNode(
        label = title.ifBlank { "核心主题" },
        colorIndex = 0,
        layoutType = MindMapLayoutType.LOGIC_RIGHT.name,
        themeId = MindMapTheme.RAINBOW.name,
        children = listOf(
            MindMapNode(
                label = "核心方向 1",
                colorIndex = 1,
                badge = "⭐",
                children = listOf(
                    MindMapNode(label = "关键拆解要点 A", colorIndex = 1),
                    MindMapNode(label = "关键拆解要点 B", colorIndex = 1)
                )
            ),
            MindMapNode(
                label = "执行路径 2",
                colorIndex = 2,
                badge = "🔥",
                children = listOf(MindMapNode(label = "立刻落地第一步", colorIndex = 2))
            ),
            MindMapNode(label = "灵感延伸 3", colorIndex = 3, badge = "💡")
        )
    )

    /**
     * Wraps long CJK/English labels cleanly into 1..3 phone-friendly lines so nodes never
     * stretch horizontally off small mobile screens or abruptly truncate with "...".
     */
    fun wrapLabel(label: String, badge: String = "", depth: Int = 1): List<String> {
        val full = if (badge.isNotBlank()) "$badge $label" else label
        val clean = full.trim().ifEmpty { "新节点" }
        val maxVisualUnits = when (depth) {
            0 -> 20
            1 -> 22
            else -> 24
        }
        val lines = mutableListOf<String>()
        val cur = StringBuilder()
        var units = 0
        for (ch in clean) {
            if (ch == '\n') {
                if (cur.isNotEmpty()) {
                    lines.add(cur.toString())
                    cur.clear()
                    units = 0
                }
                continue
            }
            val w = if (ch.code > 127) 2 else 1
            if (units + w > maxVisualUnits && cur.isNotEmpty()) {
                lines.add(cur.toString())
                cur.clear()
                units = 0
                if (lines.size >= 3) break
            }
            cur.append(ch)
            units += w
        }
        if (cur.isNotEmpty() && lines.size < 3) {
            lines.add(cur.toString())
        }
        return lines.ifEmpty { listOf("新节点") }
    }

    fun estimateNodeWidth(label: String): Float = measureNodeBox(label, "", 1).first

    fun measureNodeBox(label: String, badge: String, depth: Int): Pair<Float, Float> {
        val lines = wrapLabel(label, badge, depth)
        var maxUnits = 0
        for (line in lines) {
            var lineUnits = 0
            for (ch in line) {
                lineUnits += if (ch.code > 127) 2 else 1
            }
            if (lineUnits > maxUnits) maxUnits = lineUnits
        }
        val charUnitPx = when (depth) {
            0 -> 10.0f
            1 -> 8.8f
            else -> 8.0f
        }
        val padH = when (depth) {
            0 -> 44f
            1 -> 34f
            else -> 20f
        }
        val minW = when (depth) {
            0 -> 132f
            1 -> 104f
            else -> 76f
        }
        val maxW = when (depth) {
            0 -> 252f
            1 -> 238f
            else -> 224f
        }
        val width = (padH + maxUnits * charUnitPx).coerceIn(minW, maxW)
        val lineH = when (depth) {
            0 -> 24f
            1 -> 21f
            else -> 19f
        }
        val padV = when (depth) {
            0 -> 28f
            1 -> 20f
            else -> 12f
        }
        val height = padV + lines.size * lineH
        return width to height
    }

    fun computeLayout(root: MindMapNode): MindMapLayoutResult {
        val type = MindMapLayoutType.fromName(root.layoutType)
        return when (type) {
            MindMapLayoutType.LOGIC_RIGHT -> computeDirectionalTree(root, side = 1, type = type)
            MindMapLayoutType.LOGIC_LEFT -> computeDirectionalTree(root, side = -1, type = type)
            MindMapLayoutType.MIND_BALANCED -> computeBalancedMindMap(root)
            MindMapLayoutType.ORG_DOWN -> computeOrgChart(root)
        }
    }

    private fun computeDirectionalTree(
        root: MindMapNode,
        side: Int,
        type: MindMapLayoutType
    ): MindMapLayoutResult {
        val boxes = HashMap<String, Pair<Float, Float>>()
        val subtreeH = HashMap<String, Float>()
        val subtreeW = HashMap<String, Float>()

        fun measure(node: MindMapNode, depth: Int): Pair<Float, Float> {
            val (w, h) = measureNodeBox(node.label, node.badge, depth)
            boxes[node.id] = w to h
            if (node.collapsed || node.children.isEmpty()) {
                subtreeW[node.id] = w
                subtreeH[node.id] = h
                return w to h
            }
            val gapV = if (depth == 0) V_GAP_BRANCH else V_GAP_LEAF
            val gapH = if (depth == 0) H_GAP_ROOT else H_GAP_SUB
            var totalH = 0f
            var maxChildW = 0f
            node.children.forEachIndexed { idx, child ->
                if (idx > 0) totalH += gapV
                val (cw, ch) = measure(child, depth + 1)
                totalH += ch
                maxChildW = maxOf(maxChildW, cw)
            }
            val finalH = maxOf(h, totalH)
            val finalW = w + gapH + maxChildW
            subtreeW[node.id] = finalW
            subtreeH[node.id] = finalH
            return finalW to finalH
        }

        val (rootTotalW, rootTotalH) = measure(root, 0)
        val positioned = ArrayList<PositionedMindNode>()
        val pad = 48f

        fun place(node: MindMapNode, parentId: String?, depth: Int, anchorX: Float, topY: Float) {
            val (w, h) = boxes[node.id] ?: (120f to 44f)
            val blockH = subtreeH[node.id] ?: h
            val centerY = topY + blockH / 2f
            val x = if (side >= 0) anchorX else anchorX - w
            val lines = wrapLabel(node.label, node.badge, depth)
            positioned.add(
                PositionedMindNode(
                    node = node,
                    parentId = parentId,
                    depth = depth,
                    x = x,
                    y = centerY,
                    width = w,
                    height = h,
                    side = if (depth == 0) 0 else side,
                    lines = lines
                )
            )
            if (!node.collapsed && node.children.isNotEmpty()) {
                val gapV = if (depth == 0) V_GAP_BRANCH else V_GAP_LEAF
                val gapH = if (depth == 0) H_GAP_ROOT else H_GAP_SUB
                val childrenSum = node.children.sumOf { (subtreeH[it.id] ?: 40f).toDouble() }.toFloat() +
                    gapV * (node.children.size - 1)
                var childTop = centerY - childrenSum / 2f
                val nextAnchor = if (side >= 0) x + w + gapH else x - gapH
                node.children.forEach { child ->
                    val ch = subtreeH[child.id] ?: 40f
                    place(child, node.id, depth + 1, nextAnchor, childTop)
                    childTop += ch + gapV
                }
            }
        }

        val startAnchor = if (side >= 0) pad else pad + rootTotalW
        place(root, null, 0, startAnchor, pad)
        return MindMapLayoutResult(
            nodes = positioned,
            totalWidth = rootTotalW + pad * 2,
            totalHeight = rootTotalH + pad * 2,
            layoutType = type
        )
    }

    /**
     * Classic XMind Balanced Map: Central Topic sits in the middle while primary branches
     * radiate symmetrically to both Right and Left sides.
     */
    private fun computeBalancedMindMap(root: MindMapNode): MindMapLayoutResult {
        val boxes = HashMap<String, Pair<Float, Float>>()
        val subtreeH = HashMap<String, Float>()
        val subtreeW = HashMap<String, Float>()

        fun measureSub(node: MindMapNode, depth: Int): Pair<Float, Float> {
            val (w, h) = measureNodeBox(node.label, node.badge, depth)
            boxes[node.id] = w to h
            if (node.collapsed || node.children.isEmpty()) {
                subtreeW[node.id] = w
                subtreeH[node.id] = h
                return w to h
            }
            var totalH = 0f
            var maxChildW = 0f
            node.children.forEachIndexed { idx, child ->
                if (idx > 0) totalH += V_GAP_LEAF
                val (cw, ch) = measureSub(child, depth + 1)
                totalH += ch
                maxChildW = maxOf(maxChildW, cw)
            }
            val finalH = maxOf(h, totalH)
            val finalW = w + H_GAP_SUB + maxChildW
            subtreeW[node.id] = finalW
            subtreeH[node.id] = finalH
            return finalW to finalH
        }

        val (rootW, rootH) = measureNodeBox(root.label, root.badge, 0)
        boxes[root.id] = rootW to rootH

        val rightChildren = mutableListOf<MindMapNode>()
        val leftChildren = mutableListOf<MindMapNode>()
        if (!root.collapsed) {
            root.children.forEachIndexed { idx, child ->
                if (idx % 2 == 0) rightChildren.add(child) else leftChildren.add(child)
            }
        }

        val rightW = rightChildren.maxOfOrNull { measureSub(it, 1).first } ?: 0f
        val leftW = leftChildren.maxOfOrNull { measureSub(it, 1).first } ?: 0f

        val rightTotalH = if (rightChildren.isEmpty()) 0f else {
            rightChildren.sumOf { (subtreeH[it.id] ?: 44f).toDouble() }.toFloat() +
                V_GAP_BRANCH * (rightChildren.size - 1)
        }
        val leftTotalH = if (leftChildren.isEmpty()) 0f else {
            leftChildren.sumOf { (subtreeH[it.id] ?: 44f).toDouble() }.toFloat() +
                V_GAP_BRANCH * (leftChildren.size - 1)
        }

        val pad = 52f
        val contentH = maxOf(rootH, rightTotalH, leftTotalH)
        val centerY = pad + contentH / 2f
        val leftSpan = if (leftChildren.isEmpty()) 0f else leftW + H_GAP_ROOT
        val rightSpan = if (rightChildren.isEmpty()) 0f else rightW + H_GAP_ROOT
        val rootX = pad + leftSpan

        val positioned = ArrayList<PositionedMindNode>()
        positioned.add(
            PositionedMindNode(
                node = root,
                parentId = null,
                depth = 0,
                x = rootX,
                y = centerY,
                width = rootW,
                height = rootH,
                side = 0,
                lines = wrapLabel(root.label, root.badge, 0)
            )
        )

        fun placeBranch(node: MindMapNode, parentId: String, depth: Int, side: Int, anchorX: Float, topY: Float) {
            val (w, h) = boxes[node.id] ?: (110f to 40f)
            val blockH = subtreeH[node.id] ?: h
            val cy = topY + blockH / 2f
            val x = if (side >= 0) anchorX else anchorX - w
            positioned.add(
                PositionedMindNode(
                    node = node,
                    parentId = parentId,
                    depth = depth,
                    x = x,
                    y = cy,
                    width = w,
                    height = h,
                    side = side,
                    lines = wrapLabel(node.label, node.badge, depth)
                )
            )
            if (!node.collapsed && node.children.isNotEmpty()) {
                val sum = node.children.sumOf { (subtreeH[it.id] ?: 36f).toDouble() }.toFloat() +
                    V_GAP_LEAF * (node.children.size - 1)
                var childTop = cy - sum / 2f
                val nextAnchor = if (side >= 0) x + w + H_GAP_SUB else x - H_GAP_SUB
                node.children.forEach { ch ->
                    val chH = subtreeH[ch.id] ?: 36f
                    placeBranch(ch, node.id, depth + 1, side, nextAnchor, childTop)
                    childTop += chH + V_GAP_LEAF
                }
            }
        }

        if (rightChildren.isNotEmpty()) {
            var curY = centerY - rightTotalH / 2f
            rightChildren.forEach { child ->
                val chH = subtreeH[child.id] ?: 44f
                placeBranch(child, root.id, 1, +1, rootX + rootW + H_GAP_ROOT, curY)
                curY += chH + V_GAP_BRANCH
            }
        }
        if (leftChildren.isNotEmpty()) {
            var curY = centerY - leftTotalH / 2f
            leftChildren.forEach { child ->
                val chH = subtreeH[child.id] ?: 44f
                placeBranch(child, root.id, 1, -1, rootX - H_GAP_ROOT, curY)
                curY += chH + V_GAP_BRANCH
            }
        }

        return MindMapLayoutResult(
            nodes = positioned,
            totalWidth = pad * 2 + leftSpan + rootW + rightSpan,
            totalHeight = pad * 2 + contentH,
            layoutType = MindMapLayoutType.MIND_BALANCED
        )
    }

    /**
     * Top-down Organization Chart with clean orthogonal connectors.
     */
    private fun computeOrgChart(root: MindMapNode): MindMapLayoutResult {
        val boxes = HashMap<String, Pair<Float, Float>>()
        val subtreeW = HashMap<String, Float>()
        val subtreeH = HashMap<String, Float>()

        fun measure(node: MindMapNode, depth: Int): Pair<Float, Float> {
            val (w, h) = measureNodeBox(node.label, node.badge, depth)
            boxes[node.id] = w to h
            if (node.collapsed || node.children.isEmpty()) {
                subtreeW[node.id] = w
                subtreeH[node.id] = h
                return w to h
            }
            var sumW = 0f
            var maxChildH = 0f
            node.children.forEachIndexed { idx, child ->
                if (idx > 0) sumW += ORG_H_GAP
                val (cw, ch) = measure(child, depth + 1)
                sumW += cw
                maxChildH = maxOf(maxChildH, ch)
            }
            val finalW = maxOf(w, sumW)
            val finalH = h + ORG_V_GAP + maxChildH
            subtreeW[node.id] = finalW
            subtreeH[node.id] = finalH
            return finalW to finalH
        }

        val (totalW, totalH) = measure(root, 0)
        val positioned = ArrayList<PositionedMindNode>()
        val pad = 48f

        fun place(node: MindMapNode, parentId: String?, depth: Int, leftX: Float, topY: Float) {
            val (w, h) = boxes[node.id] ?: (120f to 44f)
            val blockW = subtreeW[node.id] ?: w
            val x = leftX + (blockW - w) / 2f
            val centerY = topY + h / 2f
            positioned.add(
                PositionedMindNode(
                    node = node,
                    parentId = parentId,
                    depth = depth,
                    x = x,
                    y = centerY,
                    width = w,
                    height = h,
                    side = 0,
                    lines = wrapLabel(node.label, node.badge, depth)
                )
            )
            if (!node.collapsed && node.children.isNotEmpty()) {
                val childrenW = node.children.sumOf { (subtreeW[it.id] ?: 100f).toDouble() }.toFloat() +
                    ORG_H_GAP * (node.children.size - 1)
                var childLeft = leftX + (blockW - childrenW) / 2f
                val childTop = topY + h + ORG_V_GAP
                node.children.forEach { child ->
                    val cw = subtreeW[child.id] ?: 100f
                    place(child, node.id, depth + 1, childLeft, childTop)
                    childLeft += cw + ORG_H_GAP
                }
            }
        }

        place(root, null, 0, pad, pad)
        return MindMapLayoutResult(
            nodes = positioned,
            totalWidth = totalW + pad * 2,
            totalHeight = totalH + pad * 2,
            layoutType = MindMapLayoutType.ORG_DOWN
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

    /**
     * XMind Enter-key equivalent: adds a sibling directly beneath the selected node.
     * If called on the root itself, appends a primary branch.
     */
    fun addSibling(root: MindMapNode, targetId: String, label: String): Pair<MindMapNode, String> {
        val clean = label.trim().ifEmpty { "新同级节点" }
        if (root.id == targetId) {
            val nextColor = (root.children.size % 6) + 1
            val child = MindMapNode(label = clean, colorIndex = nextColor)
            return root.copy(collapsed = false, children = root.children + child) to child.id
        }

        var createdId = targetId
        fun walk(node: MindMapNode): MindMapNode {
            val idx = node.children.indexOfFirst { it.id == targetId }
            if (idx >= 0) {
                val color = if (node.colorIndex == 0) (node.children.size % 6) + 1 else node.colorIndex
                val sibling = MindMapNode(label = clean, colorIndex = color)
                createdId = sibling.id
                val mutable = node.children.toMutableList()
                mutable.add(idx + 1, sibling)
                return node.copy(children = mutable)
            }
            return node.copy(children = node.children.map { walk(it) })
        }

        return walk(root) to createdId
    }

    fun moveNodeOrder(root: MindMapNode, nodeId: String, delta: Int): MindMapNode {
        if (root.id == nodeId) return root
        val idx = root.children.indexOfFirst { it.id == nodeId }
        if (idx >= 0) {
            val target = idx + delta
            if (target !in root.children.indices) return root
            val mutable = root.children.toMutableList()
            val item = mutable.removeAt(idx)
            mutable.add(target, item)
            return root.copy(children = mutable)
        }
        return root.copy(children = root.children.map { moveNodeOrder(it, nodeId, delta) })
    }

    fun updateLabel(root: MindMapNode, nodeId: String, newLabel: String): MindMapNode {
        if (root.id == nodeId) {
            return root.copy(label = newLabel.trim().ifEmpty { root.label })
        }
        return root.copy(children = root.children.map { updateLabel(it, nodeId, newLabel) })
    }

    fun setBadge(root: MindMapNode, nodeId: String, badge: String): MindMapNode {
        if (root.id == nodeId) {
            return root.copy(badge = badge)
        }
        return root.copy(children = root.children.map { setBadge(it, nodeId, badge) })
    }

    fun setLayoutType(root: MindMapNode, layoutType: MindMapLayoutType): MindMapNode =
        root.copy(layoutType = layoutType.name)

    fun setTheme(root: MindMapNode, theme: MindMapTheme): MindMapNode =
        root.copy(themeId = theme.name)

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
        if (root.id == nodeId) return root
        return root.copy(
            children = root.children
                .filterNot { it.id == nodeId }
                .map { deleteNode(it, nodeId) }
        )
    }

    fun countNodes(root: MindMapNode): Int = 1 + root.children.sumOf { countNodes(it) }

    fun countDescendants(node: MindMapNode): Int = node.children.sumOf { 1 + countDescendants(it) }

    fun toOutlineText(root: MindMapNode): String {
        val sb = StringBuilder()
        fun walk(node: MindMapNode, depth: Int) {
            val badgePrefix = if (node.badge.isNotBlank()) "${node.badge} " else ""
            if (depth == 0) {
                sb.appendLine("# $badgePrefix${node.label}")
            } else {
                sb.append("  ".repeat(depth - 1))
                sb.appendLine("- $badgePrefix${node.label}")
            }
            node.children.forEach { walk(it, depth + 1) }
        }
        walk(root, 0)
        return sb.toString().trimEnd()
    }

    /**
     * Parses indented bullet lists or Markdown headings into a structured MindMap tree,
     * preserving existing layoutType & themeId if provided.
     */
    fun fromOutlineText(
        fallbackTitle: String,
        rawText: String,
        preserveLayout: String = MindMapLayoutType.LOGIC_RIGHT.name,
        preserveTheme: String = MindMapTheme.RAINBOW.name
    ): MindMapNode {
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
            layoutType = preserveLayout,
            themeId = preserveTheme,
            children = topDrafts.mapIndexed { i, d -> toNode(d, (i % 6) + 1) }
        )
    }

    /**
     * One-tap panoramic XMind map auto-generated from any multimodal CapsuleNote.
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
                                children = lines.map { MindMapNode(label = it.take(48), colorIndex = c) }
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
                                badge = "✅",
                                children = block.checklistItems.map { item ->
                                    val prefix = if (item.checked) "✓ " else "○ "
                                    MindMapNode(label = (prefix + item.text).take(48), colorIndex = c)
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
                            badge = "⭐",
                            children = block.text.lines()
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .take(5)
                                .map { MindMapNode(label = it.take(48), colorIndex = c) }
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
                    branches.add(MindMapNode(label = "手写涂鸦 (${block.drawingStrokes.size}笔)", colorIndex = c, badge = "💡"))
                }
                BlockType.IMAGE, BlockType.AUDIO, BlockType.VIDEO,
                BlockType.LOCAL_TEXT_FILE, BlockType.LOCAL_FILE, BlockType.WEB_RESOURCE -> {
                    val label = block.displayName.ifBlank { block.uri.take(28) }.ifBlank { block.type.name }
                    branches.add(MindMapNode(label = "[${block.type.name}] $label".take(42), colorIndex = c))
                }
            }
        }

        return MindMapNode(
            label = note.title.ifBlank { "未命名胶囊" },
            colorIndex = 0,
            layoutType = MindMapLayoutType.MIND_BALANCED.name,
            themeId = MindMapTheme.RAINBOW.name,
            children = branches.ifEmpty { createDefaultRoot(note.title).children }
        )
    }
}
