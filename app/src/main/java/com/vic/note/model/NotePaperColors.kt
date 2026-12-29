package com.vic.note.model

import androidx.compose.ui.graphics.Color

/**
 * Refined Morandi-pastel fine paper tints for Light & Dark modes.
 * Keeps card typography effortlessly readable without harsh neon saturation.
 */
enum class NotePaperColor(
    val id: String,
    val label: String,
    val lightHex: Long,
    val darkHex: Long,
    val swatchHex: Long
) {
    DEFAULT("default", "典雅纯纸", 0xFFFFFFFF, 0xFF191C22, 0xFFF7F4EE),
    GOKU_PEACH("goku_peach", "暖杏浅橘", 0xFFFFF5EC, 0xFF261E19, 0xFFF2B688),
    KAME_SKY("kame_sky", "雾霭灰蓝", 0xFFF2F6FC, 0xFF18202C, 0xFF8FB4E8),
    SHENRON_MINT("shenron_mint", "松霜薄荷", 0xFFF1F9F5, 0xFF16241F, 0xFF7EC9A8),
    SAIYAN_GOLD("saiyan_gold", "羊皮浅金", 0xFFFDF9EC, 0xFF262318, 0xFFE9CD74),
    GOHAN_LAVENDER("gohan_lavender", "烟紫丁香", 0xFFF7F3FC, 0xFF211C2B, 0xFFB8A0E3),
    BULMA_ROSE("bulma_rose", "浅樱藕粉", 0xFFFCF3F6, 0xFF291B21, 0xFFE6A1B9),
    CAPSULE_SLATE("capsule_slate", "云石冷灰", 0xFFF4F5F7, 0xFF1E222A, 0xFFA6B0BF);

    fun cardColor(isDark: Boolean): Color {
        val base = Color(if (isDark) darkHex else lightHex)
        return base.copy(alpha = if (isDark) 0.90f else 0.94f)
    }

    fun swatchColor(): Color = Color(swatchHex)

    companion object {
        fun fromId(id: String): NotePaperColor =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
