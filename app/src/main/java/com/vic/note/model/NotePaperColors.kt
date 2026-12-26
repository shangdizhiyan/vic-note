package com.vic.note.model

import androidx.compose.ui.graphics.Color

enum class NotePaperColor(
    val id: String,
    val label: String,
    val lightHex: Long,
    val darkHex: Long,
    val swatchHex: Long
) {
    DEFAULT("default", "经典暖纸", 0xFFFFFFFF, 0xFF161F33, 0xFFFFF8EE),
    GOKU_PEACH("goku_peach", "悟空浅橘", 0xFFFFEFE0, 0xFF2B1D14, 0xFFFFB26B),
    KAME_SKY("kame_sky", "龟派浅蓝", 0xFFE8F2FF, 0xFF132238, 0xFF60A5FA),
    SHENRON_MINT("shenron_mint", "神龙薄荷", 0xFFE6F9F0, 0xFF102A22, 0xFF34D399),
    SAIYAN_GOLD("saiyan_gold", "超赛浅金", 0xFFFFF8D6, 0xFF2B2511, 0xFFFACC15),
    GOHAN_LAVENDER("gohan_lavender", "悟饭淡紫", 0xFFF3EBFF, 0xFF211734, 0xFFA78BFA),
    BULMA_ROSE("bulma_rose", "胶囊樱粉", 0xFFFFEBF2, 0xFF2E1622, 0xFFF472B6),
    CAPSULE_SLATE("capsule_slate", "星际冷灰", 0xFFF1F5F9, 0xFF1E2636, 0xFF94A3B8);

    fun cardColor(isDark: Boolean): Color {
        val base = Color(if (isDark) darkHex else lightHex)
        return base.copy(alpha = if (isDark) 0.84f else 0.90f)
    }

    fun swatchColor(): Color = Color(swatchHex)

    companion object {
        fun fromId(id: String): NotePaperColor =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
