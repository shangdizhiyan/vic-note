package com.vic.note.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class BlockType {
    TEXT,
    CHECKLIST,
    TOGGLE,
    CALLOUT,
    CODE,
    MINDMAP,
    LOCAL_TEXT_FILE,
    IMAGE,
    AUDIO,
    VIDEO,
    LOCAL_FILE,
    WEB_RESOURCE
}

@Serializable
data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val checked: Boolean = false
)

@Serializable
data class MindMapNode(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "中心主题",
    val colorIndex: Int = 0,
    val collapsed: Boolean = false,
    val children: List<MindMapNode> = emptyList()
)

@Serializable
data class NoteBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType,
    val text: String = "",
    val uri: String = "",
    val localCachedPath: String = "",
    val displayName: String = "",
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val isRemote: Boolean = false,
    val previewSnippet: String = "",
    val checklistItems: List<ChecklistItem> = emptyList(),
    val mindMapRoot: MindMapNode? = null
) {
    /** Prefer locally cached/copied file if available, otherwise fall back to original URI. */
    fun effectiveSource(): String = localCachedPath.ifBlank { uri }

    fun isCachedLocally(): Boolean = localCachedPath.isNotBlank()
}

@Serializable
data class CapsuleNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val starCount: Int = 4,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val blocks: List<NoteBlock> = listOf(NoteBlock(type = BlockType.TEXT)),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
