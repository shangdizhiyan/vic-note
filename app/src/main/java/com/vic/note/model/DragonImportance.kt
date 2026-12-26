package com.vic.note.model

import androidx.compose.ui.graphics.Color

enum class NoteSortMode(val label: String) {
    UPDATED_DESC("按时间"),
    IMPORTANCE_DESC("按重要度")
}

enum class DragonImportanceLevel(
    val stars: Int,
    val ballName: String,
    val rankTitle: String,
    val description: String,
    val badgeColorHex: Long
) {
    ONE_STAR(1, "一星球", "日常闪念", "碎片灵感、随手临时备忘", 0xFF64748B),
    TWO_STAR(2, "二星球", "普通笔记", "常规记录、日常资料摘录", 0xFF0096C7),
    THREE_STAR(3, "三星球", "待办关注", "近期需要跟进的小事项", 0xFF00A86B),
    FOUR_STAR(4, "四星球", "核心常备", "经典四星 · 高频常用笔记", 0xFF1D4ED8),
    FIVE_STAR(5, "五星球", "重点攻坚", "关键项目、重要方案与复盘", 0xFFFF6B00),
    SIX_STAR(6, "六星球", "超级赛亚", "高优先级、紧急必看资产", 0xFFEAB308),
    SEVEN_STAR(7, "七星球", "神龙必达", "最高级核心目标 · 触发神龙背景", 0xFFD91E18);

    fun accentColor(): Color = Color(badgeColorHex)

    companion object {
        fun fromStars(stars: Int): DragonImportanceLevel {
            val clamped = stars.coerceIn(1, 7)
            return entries.first { it.stars == clamped }
        }
    }
}
