package com.vic.note.data

import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.NoteBlock
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DayActivity(
    val dayKey: String,
    val count: Int
)

data class VaultMediaItem(
    val noteId: String,
    val noteTitle: String,
    val noteStarCount: Int,
    val block: NoteBlock
)

enum class VaultMediaCategory(val label: String, val blockType: BlockType) {
    IMAGE("图片", BlockType.IMAGE),
    AUDIO("音频", BlockType.AUDIO),
    VIDEO("视频", BlockType.VIDEO),
    TEXT_FILE("文本文件", BlockType.LOCAL_TEXT_FILE),
    ATTACHMENT("附件", BlockType.LOCAL_FILE),
    WEB("网络链接", BlockType.WEB_RESOURCE)
}

enum class NoteTemplateType(val label: String, val subtitle: String, val defaultStars: Int) {
    BLANK("空白胶囊", "纯自由多模态画布", 4),
    DAILY("每日修炼日志", "Obsidian + Flomo 风格日报", 5),
    STUDY("深度拆解笔记", "读书 / 视频 / 资料结构化吸收", 6),
    PROJECT("项目作战室", "Notion 风格任务 + 文件汇总", 7)
}

object KnowledgeGraphEngine {

    private val wikiLinkRegex = Regex("\\[\\[([^\\[\\]\\n]{1,80})\\]\\]")
    private val hashtagRegex = Regex("(?:^|\\s)#([\\p{L}\\p{N}_\\-/]{1,32})")

    fun extractWikiLinksFromText(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return wikiLinkRegex.findAll(text)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }

    fun extractWikiLinks(note: CapsuleNote): List<String> {
        val result = LinkedHashSet<String>()
        note.blocks.forEach { block ->
            result.addAll(extractWikiLinksFromText(block.text))
            result.addAll(extractWikiLinksFromText(block.displayName))
            block.checklistItems.forEach { item ->
                result.addAll(extractWikiLinksFromText(item.text))
            }
        }
        return result.toList()
    }

    fun extractInlineHashtags(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return hashtagRegex.findAll(text)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }

    fun findBacklinks(target: CapsuleNote, allNotes: List<CapsuleNote>): List<CapsuleNote> {
        val title = target.title.trim()
        if (title.isEmpty()) return emptyList()
        return allNotes.filter { other ->
            !other.isTrashed &&
                !other.locked &&
                other.id != target.id &&
                extractWikiLinks(other).any { link -> link.equals(title, ignoreCase = true) }
        }
    }

    fun buildActivityHeatmap(
        notes: List<CapsuleNote>,
        days: Int = 28,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DayActivity> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val countsByDay = HashMap<String, Int>()
        notes.filterNot { it.isTrashed }.forEach { note ->
            val createdKey = fmt.format(Date(note.createdAt))
            countsByDay[createdKey] = (countsByDay[createdKey] ?: 0) + 1
            val updatedKey = fmt.format(Date(note.updatedAt))
            if (updatedKey != createdKey) {
                countsByDay[updatedKey] = (countsByDay[updatedKey] ?: 0) + 1
            }
        }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        val out = ArrayList<DayActivity>(days)
        repeat(days) {
            val key = fmt.format(cal.time)
            out.add(DayActivity(dayKey = key, count = countsByDay[key] ?: 0))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return out
    }

    fun todayDateTitle(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return "修炼日记 · ${fmt.format(Date(nowMillis))}"
    }

    fun createFromTemplate(
        template: NoteTemplateType,
        nowMillis: Long = System.currentTimeMillis()
    ): CapsuleNote {
        return when (template) {
            NoteTemplateType.BLANK -> CapsuleNote(
                title = "",
                starCount = template.defaultStars,
                blocks = listOf(NoteBlock(type = BlockType.TEXT))
            )

            NoteTemplateType.DAILY -> CapsuleNote(
                title = todayDateTitle(nowMillis),
                starCount = template.defaultStars,
                tags = listOf("日记", "每日复盘"),
                blocks = listOf(
                    NoteBlock(
                        type = BlockType.CALLOUT,
                        displayName = "今日核心突破",
                        text = "今天最重要的一件事是什么？"
                    ),
                    NoteBlock(
                        type = BlockType.CHECKLIST,
                        displayName = "今日修炼清单",
                        checklistItems = listOf(
                            ChecklistItem(text = "完成最关键的 1 件高价值任务"),
                            ChecklistItem(text = "记录 1 条灵感或踩坑复盘"),
                            ChecklistItem(text = "用 [[双链]] 关联一篇旧胶囊")
                        )
                    ),
                    NoteBlock(
                        type = BlockType.TEXT,
                        text = "灵感与随手记：\n"
                    )
                )
            )

            NoteTemplateType.STUDY -> CapsuleNote(
                title = "深度拆解：",
                starCount = template.defaultStars,
                tags = listOf("深度拆解", "知识库"),
                blocks = listOf(
                    NoteBlock(
                        type = BlockType.CALLOUT,
                        displayName = "一句话核心结论",
                        text = "用自己的话总结这份资料最值钱的 1 个洞见..."
                    ),
                    NoteBlock(
                        type = BlockType.TOGGLE,
                        displayName = "原始摘录 / 详细细节（点击展开）",
                        text = "把长段摘录、逐字稿或背景材料折叠收在这里，保持主界面清爽。"
                    ),
                    NoteBlock(
                        type = BlockType.CHECKLIST,
                        displayName = "可落地行动项",
                        checklistItems = listOf(
                            ChecklistItem(text = "把学到的第一条技巧立刻实战验证")
                        )
                    )
                )
            )

            NoteTemplateType.PROJECT -> CapsuleNote(
                title = "项目作战室：",
                starCount = template.defaultStars,
                tags = listOf("项目", "作战室"),
                blocks = listOf(
                    NoteBlock(
                        type = BlockType.CALLOUT,
                        displayName = "目标与验收标准",
                        text = "明确交付物、截止时间与关键风险点。"
                    ),
                    NoteBlock(
                        type = BlockType.CHECKLIST,
                        displayName = "里程碑拆解",
                        checklistItems = listOf(
                            ChecklistItem(text = "P0 最小闭环验证"),
                            ChecklistItem(text = "收集核心文件/音视频/网页资料到下方胶囊块")
                        )
                    ),
                    NoteBlock(
                        type = BlockType.CODE,
                        displayName = "bash",
                        text = "# 常用命令 / 配置备忘\n"
                    )
                )
            )
        }
    }

    fun calculatePowerLevel(notes: List<CapsuleNote>): Int {
        var power = 0
        notes.filterNot { it.isTrashed }.forEach { note ->
            power += 120 + note.starCount * 60
            note.blocks.forEach { block ->
                power += 45 + (block.text.length / 6).coerceAtMost(400)
                if (block.type == BlockType.CHECKLIST) {
                    power += block.checklistItems.count { it.checked } * 35
                }
                if (block.isCachedLocally()) power += 50
            }
        }
        return power
    }

    fun countNoteCharacters(note: CapsuleNote): Int {
        var total = note.title.trim().length
        note.blocks.forEach { block ->
            total += block.text.count { !it.isWhitespace() }
            block.checklistItems.forEach { item ->
                total += item.text.count { !it.isWhitespace() }
            }
            block.mindMapRoot?.let { root ->
                total += MindMapEngine.toOutlineText(root).count { !it.isWhitespace() }
            }
        }
        return total
    }

    fun collectVaultMedia(
        notes: List<CapsuleNote>,
        category: VaultMediaCategory? = null,
        includeLocked: Boolean = false
    ): List<VaultMediaItem> {
        val allowed = if (category != null) setOf(category.blockType) else VaultMediaCategory.entries.map { it.blockType }.toSet()
        val out = ArrayList<VaultMediaItem>()
        notes.forEach { note ->
            if (note.isTrashed) return@forEach
            if (!includeLocked && note.locked) return@forEach
            note.blocks.forEach { block ->
                if (block.type in allowed) {
                    out.add(
                        VaultMediaItem(
                            noteId = note.id,
                            noteTitle = note.title.ifBlank { "未命名胶囊" },
                            noteStarCount = note.starCount,
                            block = block
                        )
                    )
                }
            }
        }
        return out
    }

    fun collectAllTagsWithCount(notes: List<CapsuleNote>): List<Pair<String, Int>> {
        val counts = LinkedHashMap<String, Int>()
        notes.filterNot { it.isTrashed || it.locked }.forEach { note ->
            note.tags.forEach { tag ->
                counts[tag] = (counts[tag] ?: 0) + 1
            }
        }
        return counts.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }

    fun exportNoteAsMarkdown(note: CapsuleNote): String {
        val sb = StringBuilder()
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        sb.appendLine("---")
        sb.appendLine("title: \"${note.title.ifBlank { "未命名胶囊笔记" }.replace("\"", "\\\"")}\"")
        sb.appendLine("stars: ${note.starCount}")
        if (note.tags.isNotEmpty()) {
            sb.appendLine("tags: [${note.tags.joinToString(", ")}]")
        }
        sb.appendLine("updated: \"${fmt.format(Date(note.updatedAt))}\"")
        sb.appendLine("---")
        sb.appendLine()
        sb.appendLine("# ${note.title.ifBlank { "未命名胶囊笔记" }}")
        sb.appendLine()

        note.blocks.forEach { block ->
            when (block.type) {
                BlockType.TEXT -> {
                    if (block.text.isNotBlank()) {
                        sb.appendLine(block.text)
                        sb.appendLine()
                    }
                }

                BlockType.CHECKLIST -> {
                    if (block.displayName.isNotBlank()) {
                        sb.appendLine("### ${block.displayName}")
                    }
                    block.checklistItems.forEach { item ->
                        val mark = if (item.checked) "x" else " "
                        sb.appendLine("- [$mark] ${item.text}")
                    }
                    sb.appendLine()
                }

                BlockType.TOGGLE -> {
                    sb.appendLine("<details>")
                    sb.appendLine("<summary>${block.displayName.ifBlank { "折叠详情" }}</summary>")
                    sb.appendLine()
                    sb.appendLine(block.text)
                    sb.appendLine("</details>")
                    sb.appendLine()
                }

                BlockType.CALLOUT -> {
                    sb.appendLine("> [!NOTE] ${block.displayName.ifBlank { "高亮提示" }}")
                    block.text.lines().forEach { line ->
                        sb.appendLine("> $line")
                    }
                    sb.appendLine()
                }

                BlockType.CODE -> {
                    val lang = block.displayName.trim()
                    sb.appendLine("```$lang")
                    sb.appendLine(block.text)
                    sb.appendLine("```")
                    sb.appendLine()
                }

                BlockType.MINDMAP -> {
                    val root = block.mindMapRoot
                    if (root != null) {
                        sb.appendLine("### 🧠 思维导图：${root.label}")
                        sb.appendLine(MindMapEngine.toOutlineText(root))
                        sb.appendLine()
                    }
                }

                BlockType.DRAWING -> {
                    sb.appendLine("- **手写涂鸦画板**：共 ${block.drawingStrokes.size} 笔矢量手绘")
                    sb.appendLine()
                }

                BlockType.IMAGE -> {
                    val src = block.effectiveSource()
                    sb.appendLine("![${block.displayName.ifBlank { "image" }}]($src)")
                    if (block.text.isNotBlank()) sb.appendLine("> ${block.text}")
                    sb.appendLine()
                }

                BlockType.AUDIO, BlockType.VIDEO, BlockType.LOCAL_FILE, BlockType.LOCAL_TEXT_FILE -> {
                    val label = block.displayName.ifBlank { block.type.name }
                    sb.appendLine("- **${block.type.name}**: [$label](${block.effectiveSource()})")
                    if (block.text.isNotBlank()) sb.appendLine("  - 备注：${block.text}")
                    sb.appendLine()
                }

                BlockType.WEB_RESOURCE -> {
                    val label = block.displayName.ifBlank { block.uri }
                    sb.appendLine("- **WEB**: [$label](${block.uri})")
                    if (block.text.isNotBlank()) sb.appendLine("  - 备注：${block.text}")
                    sb.appendLine()
                }
            }
        }
        return sb.toString().trimEnd() + "\n"
    }
}
