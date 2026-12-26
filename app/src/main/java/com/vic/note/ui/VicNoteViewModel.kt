package com.vic.note.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vic.note.data.CapsuleRepository
import com.vic.note.data.MediaClassifier
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.NoteBlock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VicNoteUiState(
    val notes: List<CapsuleNote> = emptyList(),
    val activeNoteId: String? = null,
    val searchQuery: String = "",
    val starFilter: Int? = null,
    val darkTheme: Boolean = false,
    val busyMessage: String? = null,
    val toastMessage: String? = null
) {
    val activeNote: CapsuleNote?
        get() = notes.firstOrNull { it.id == activeNoteId }

    val filteredNotes: List<CapsuleNote>
        get() = notes.filter { MediaClassifier.matchesQuery(it, searchQuery, starFilter) }
}

class VicNoteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CapsuleRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(VicNoteUiState())
    val uiState: StateFlow<VicNoteUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = repository.loadAllNotes()
            _uiState.update { it.copy(notes = loaded) }
        }
    }

    fun toggleDarkTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setStarFilter(star: Int?) {
        _uiState.update { state ->
            state.copy(starFilter = if (state.starFilter == star) null else star)
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun createNewNote() {
        val newNote = CapsuleNote(
            title = "",
            starCount = _uiState.value.starFilter ?: 4,
            blocks = listOf(NoteBlock(type = BlockType.TEXT))
        )
        _uiState.update { state ->
            state.copy(
                notes = sortNotes(listOf(newNote) + state.notes),
                activeNoteId = newNote.id
            )
        }
        viewModelScope.launch { repository.saveNote(newNote) }
    }

    fun openNote(noteId: String) {
        _uiState.update { it.copy(activeNoteId = noteId) }
    }

    fun closeEditor() {
        _uiState.update { it.copy(activeNoteId = null) }
    }

    fun deleteNote(noteId: String) {
        _uiState.update { state ->
            state.copy(
                notes = state.notes.filterNot { it.id == noteId },
                activeNoteId = if (state.activeNoteId == noteId) null else state.activeNoteId,
                toastMessage = "胶囊笔记已销毁"
            )
        }
        viewModelScope.launch { repository.deleteNote(noteId) }
    }

    fun togglePin(noteId: String) {
        updateNoteById(noteId) { it.copy(pinned = !it.pinned) }
    }

    fun updateActiveTitle(title: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { it.copy(title = title) }
    }

    fun updateActiveStarCount(stars: Int) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { it.copy(starCount = stars.coerceIn(1, 7)) }
    }

    fun addTagToActive(rawTag: String) {
        val id = _uiState.value.activeNoteId ?: return
        val clean = rawTag.trim().removePrefix("#")
        if (clean.isEmpty()) return
        updateNoteById(id) { note ->
            if (clean in note.tags) note else note.copy(tags = note.tags + clean)
        }
    }

    fun removeTagFromActive(tag: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note -> note.copy(tags = note.tags.filterNot { it == tag }) }
    }

    fun addTextBlock() {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks + NoteBlock(type = BlockType.TEXT))
        }
    }

    fun updateBlockText(blockId: String, text: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { if (it.id == blockId) it.copy(text = text) else it })
        }
    }

    fun moveBlock(blockId: String, delta: Int) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            val idx = note.blocks.indexOfFirst { it.id == blockId }
            val target = idx + delta
            if (idx < 0 || target !in note.blocks.indices) return@updateNoteById note
            val mutable = note.blocks.toMutableList()
            val item = mutable.removeAt(idx)
            mutable.add(target, item)
            note.copy(blocks = mutable)
        }
    }

    fun deleteBlock(blockId: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            val remaining = note.blocks.filterNot { it.id == blockId }
            note.copy(blocks = remaining.ifEmpty { listOf(NoteBlock(type = BlockType.TEXT)) })
        }
    }

    fun addLocalUri(uri: Uri) {
        val noteId = _uiState.value.activeNoteId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(busyMessage = "正在识别本地文件...") }
            val resolved = repository.resolveLocalUri(uri)
            val block = NoteBlock(
                type = resolved.blockType,
                uri = resolved.uriString,
                displayName = resolved.displayName,
                mimeType = resolved.mimeType,
                fileSizeBytes = resolved.fileSizeBytes,
                isRemote = false,
                previewSnippet = resolved.textSnippet
            )
            updateNoteById(noteId) { note -> note.copy(blocks = note.blocks + block) }
            _uiState.update {
                it.copy(
                    busyMessage = null,
                    toastMessage = "已装入：${resolved.displayName}"
                )
            }
        }
    }

    fun addWebUrl(rawUrl: String) {
        val noteId = _uiState.value.activeNoteId ?: return
        if (rawUrl.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyMessage = "龙珠雷达正在嗅探网络资源...") }
            val inspected = repository.inspectWebUrl(rawUrl)
            val block = NoteBlock(
                type = inspected.detectedType,
                uri = inspected.normalizedUrl,
                displayName = inspected.title,
                mimeType = inspected.mimeType,
                fileSizeBytes = inspected.contentLength,
                isRemote = true,
                previewSnippet = inspected.previewSnippet
            )
            updateNoteById(noteId) { note -> note.copy(blocks = note.blocks + block) }
            _uiState.update {
                it.copy(
                    busyMessage = null,
                    toastMessage = "已装入网络资源：${inspected.title}"
                )
            }
        }
    }

    fun cacheBlockIntoCapsule(blockId: String) {
        val note = _uiState.value.activeNote ?: return
        val block = note.blocks.firstOrNull { it.id == blockId } ?: return
        if (block.isCachedLocally()) return

        viewModelScope.launch {
            if (block.isRemote) {
                _uiState.update { it.copy(busyMessage = "正在下载离线保存到胶囊...") }
                val res = repository.downloadWebResourceToCapsule(
                    noteId = note.id,
                    url = block.uri,
                    fallbackName = block.displayName.ifBlank { "web_file" }
                )
                res.onSuccess { (path, size) ->
                    val newType = if (block.type == BlockType.WEB_RESOURCE &&
                        MediaClassifier.isTextLikeMimeOrExt(path, block.mimeType)
                    ) {
                        BlockType.LOCAL_TEXT_FILE
                    } else {
                        block.type
                    }
                    val snippet = if (newType == BlockType.LOCAL_TEXT_FILE) {
                        repository.readTextPreview(path, 600)
                    } else {
                        block.previewSnippet
                    }
                    updateNoteById(note.id) { n ->
                        n.copy(blocks = n.blocks.map {
                            if (it.id == blockId) {
                                it.copy(
                                    type = newType,
                                    localCachedPath = path,
                                    fileSizeBytes = if (size > 0) size else it.fileSizeBytes,
                                    previewSnippet = snippet
                                )
                            } else it
                        })
                    }
                    _uiState.update { it.copy(busyMessage = null, toastMessage = "已离线下载并收入胶囊！") }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            busyMessage = null,
                            toastMessage = err.localizedMessage ?: "离线下载失败"
                        )
                    }
                }
            } else {
                _uiState.update { it.copy(busyMessage = "正在拷贝副本收入胶囊...") }
                val res = repository.copyUriToCapsule(
                    noteId = note.id,
                    sourceUri = block.uri,
                    displayName = block.displayName
                )
                res.onSuccess { path ->
                    updateNoteById(note.id) { n ->
                        n.copy(blocks = n.blocks.map {
                            if (it.id == blockId) it.copy(localCachedPath = path) else it
                        })
                    }
                    _uiState.update { it.copy(busyMessage = null, toastMessage = "已收入胶囊托管，原文件删除也不受影响！") }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            busyMessage = null,
                            toastMessage = err.localizedMessage ?: "收入胶囊失败"
                        )
                    }
                }
            }
        }
    }

    suspend fun loadTextFileFullPreview(source: String): String {
        return repository.readTextPreview(source, maxChars = 16000)
    }

    fun openExternal(block: NoteBlock) {
        repository.openExternal(block).onFailure { err ->
            _uiState.update { it.copy(toastMessage = "未找到可打开该文件的应用：${err.localizedMessage ?: ""}") }
        }
    }

    private fun updateNoteById(noteId: String, transform: (CapsuleNote) -> CapsuleNote) {
        var updatedNote: CapsuleNote? = null
        _uiState.update { state ->
            val mapped = state.notes.map { note ->
                if (note.id == noteId) {
                    val next = transform(note).copy(updatedAt = System.currentTimeMillis())
                    updatedNote = next
                    next
                } else {
                    note
                }
            }
            state.copy(notes = sortNotes(mapped))
        }
        updatedNote?.let { toSave ->
            viewModelScope.launch { repository.saveNote(toSave) }
        }
    }

    private fun sortNotes(list: List<CapsuleNote>): List<CapsuleNote> =
        list.sortedWith(compareByDescending<CapsuleNote> { it.pinned }.thenByDescending { it.updatedAt })
}
