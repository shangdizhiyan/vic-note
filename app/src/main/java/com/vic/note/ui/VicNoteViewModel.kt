package com.vic.note.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vic.note.data.BackdropConfig
import com.vic.note.data.BackdropStore
import com.vic.note.data.CapsuleRepository
import com.vic.note.data.DayActivity
import com.vic.note.data.KnowledgeGraphEngine
import com.vic.note.data.MediaClassifier
import com.vic.note.data.NoteTemplateType
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.NoteBlock
import com.vic.note.model.NoteSortMode
import com.vic.note.ui.components.DragonFighterTheme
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
    val sortMode: NoteSortMode = NoteSortMode.UPDATED_DESC,
    val darkTheme: Boolean = false,
    val backdropConfig: BackdropConfig = BackdropConfig(),
    val screenTransitionIndex: Int = 0,
    val busyMessage: String? = null,
    val toastMessage: String? = null
) {
    val activeNote: CapsuleNote?
        get() = notes.firstOrNull { it.id == activeNoteId }

    val filteredNotes: List<CapsuleNote>
        get() {
            val matched = notes.filter { MediaClassifier.matchesQuery(it, searchQuery, starFilter) }
            return when (sortMode) {
                NoteSortMode.UPDATED_DESC -> matched.sortedWith(
                    compareByDescending<CapsuleNote> { it.pinned }.thenByDescending { it.updatedAt }
                )
                NoteSortMode.IMPORTANCE_DESC -> matched.sortedWith(
                    compareByDescending<CapsuleNote> { it.pinned }
                        .thenByDescending { it.starCount }
                        .thenByDescending { it.updatedAt }
                )
            }
        }

    val activityHeatmap: List<DayActivity>
        get() = KnowledgeGraphEngine.buildActivityHeatmap(notes, days = 28)

    val activeOutgoingLinks: List<String>
        get() = activeNote?.let { KnowledgeGraphEngine.extractWikiLinks(it) }.orEmpty()

    val activeBacklinks: List<CapsuleNote>
        get() = activeNote?.let { KnowledgeGraphEngine.findBacklinks(it, notes) }.orEmpty()

    /** Resolves which Dragon Ball fighter illustration to render for the current screen state. */
    val activeFighter: DragonFighterTheme
        get() {
            if (!backdropConfig.autoRotateOnScreenChange && backdropConfig.lockedFighterName != null) {
                DragonFighterTheme.entries.firstOrNull { it.name == backdropConfig.lockedFighterName }?.let { return it }
            }
            // 7-Star Shenron notes showcase Shenron on open unless user cycles manually
            val note = activeNote
            if (note != null && note.starCount == 7 && screenTransitionIndex % 2 == 1) {
                return DragonFighterTheme.SHENRON
            }
            val fighters = DragonFighterTheme.entries
            val idx = Math.floorMod(screenTransitionIndex, fighters.size)
            return fighters[idx]
        }

    /** Resolves custom user-imported Dragon Ball wallpaper (rotates on every screen transition). */
    val activeCustomWallpaperPath: String?
        get() {
            val list = backdropConfig.customWallpaperPaths
            if (list.isEmpty()) return null
            val idx = if (backdropConfig.autoRotateOnScreenChange) {
                Math.floorMod(screenTransitionIndex, list.size)
            } else {
                0
            }
            return list[idx]
        }
}

class VicNoteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CapsuleRepository(application.applicationContext)
    private val backdropStore = BackdropStore(application.applicationContext)

    private val _uiState = MutableStateFlow(VicNoteUiState())
    val uiState: StateFlow<VicNoteUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedNotes = repository.loadAllNotes()
            val loadedBackdrop = backdropStore.load()
            _uiState.update { it.copy(notes = loadedNotes, backdropConfig = loadedBackdrop) }
        }
    }

    fun toggleDarkTheme() {
        _uiState.update {
            it.copy(
                darkTheme = !it.darkTheme,
                screenTransitionIndex = it.screenTransitionIndex + 1
            )
        }
    }

    fun toggleSortMode() {
        _uiState.update { state ->
            val next = if (state.sortMode == NoteSortMode.UPDATED_DESC) {
                NoteSortMode.IMPORTANCE_DESC
            } else {
                NoteSortMode.UPDATED_DESC
            }
            state.copy(
                sortMode = next,
                toastMessage = "已切换排序：${next.label}（${if (next == NoteSortMode.IMPORTANCE_DESC) "七星→一星" else "最新编辑优先"}）"
            )
        }
    }

    fun setBackdropEnabled(enabled: Boolean) = updateBackdropConfig { it.copy(enabled = enabled) }

    fun setBackdropAutoRotate(autoRotate: Boolean) = updateBackdropConfig {
        it.copy(autoRotateOnScreenChange = autoRotate)
    }

    fun selectLockedFighter(fighter: DragonFighterTheme?) = updateBackdropConfig {
        if (fighter == null) {
            it.copy(lockedFighterName = null, autoRotateOnScreenChange = true)
        } else {
            it.copy(lockedFighterName = fighter.name, autoRotateOnScreenChange = false)
        }
    }

    fun setBackdropOpacity(opacity: Float) = updateBackdropConfig {
        it.copy(opacity = opacity.coerceIn(0.08f, 0.52f))
    }

    fun cycleCharacterNow() {
        _uiState.update { state ->
            val nextIndex = state.screenTransitionIndex + 1
            val nextState = state.copy(
                screenTransitionIndex = nextIndex,
                backdropConfig = state.backdropConfig.copy(autoRotateOnScreenChange = true)
            )
            nextState.copy(
                toastMessage = if (nextState.backdropConfig.customWallpaperPaths.isNotEmpty()) {
                    "已切换下一张相册龙珠壁纸"
                } else {
                    "背景切换为：${nextState.activeFighter.displayName}"
                }
            )
        }
    }

    fun importCustomWallpapers(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyMessage = "正在导入相册龙珠人物图包...") }
            val imported = backdropStore.importCustomWallpapers(uris)
            if (imported.isNotEmpty()) {
                val updated = _uiState.value.backdropConfig.copy(
                    enabled = true,
                    autoRotateOnScreenChange = true,
                    customWallpaperPaths = _uiState.value.backdropConfig.customWallpaperPaths + imported
                )
                backdropStore.save(updated)
                _uiState.update {
                    it.copy(
                        backdropConfig = updated,
                        screenTransitionIndex = it.screenTransitionIndex + 1,
                        busyMessage = null,
                        toastMessage = "已导入 ${imported.size} 张高清龙珠壁纸，切换界面自动轮换！"
                    )
                }
            } else {
                _uiState.update { it.copy(busyMessage = null, toastMessage = "导入图片失败") }
            }
        }
    }

    fun removeCustomWallpaper(path: String) {
        viewModelScope.launch {
            backdropStore.removeCustomWallpaper(path)
            updateBackdropConfig { cfg ->
                cfg.copy(customWallpaperPaths = cfg.customWallpaperPaths.filterNot { it == path })
            }
        }
    }

    private fun updateBackdropConfig(transform: (BackdropConfig) -> BackdropConfig) {
        val next = transform(_uiState.value.backdropConfig)
        _uiState.update { it.copy(backdropConfig = next) }
        viewModelScope.launch { backdropStore.save(next) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setStarFilter(star: Int?) {
        _uiState.update { state ->
            state.copy(
                starFilter = if (state.starFilter == star) null else star,
                screenTransitionIndex = state.screenTransitionIndex + 1
            )
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun createNoteFromTemplate(template: NoteTemplateType) {
        val base = KnowledgeGraphEngine.createFromTemplate(template)
        val note = if (template == NoteTemplateType.BLANK && _uiState.value.starFilter != null) {
            base.copy(starCount = _uiState.value.starFilter!!)
        } else {
            base
        }
        _uiState.update { state ->
            state.copy(
                notes = sortNotes(listOf(note) + state.notes),
                activeNoteId = note.id,
                screenTransitionIndex = state.screenTransitionIndex + 1
            )
        }
        viewModelScope.launch { repository.saveNote(note) }
    }

    fun openOrCreateTodayDailyNote() {
        val todayTitle = KnowledgeGraphEngine.todayDateTitle()
        val existing = _uiState.value.notes.firstOrNull { it.title.equals(todayTitle, ignoreCase = true) }
        if (existing != null) {
            openNote(existing.id)
        } else {
            createNoteFromTemplate(NoteTemplateType.DAILY)
        }
    }

    fun quickCapture(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        val tags = KnowledgeGraphEngine.extractInlineHashtags(trimmed)
        val firstLine = trimmed.lines().firstOrNull()?.trim().orEmpty()
        val autoTitle = firstLine
            .replace(Regex("#[\\p{L}\\p{N}_\\-/]+"), "")
            .trim()
            .take(26)
            .ifBlank { "闪电胶囊" }

        val looksLikeSingleUrl = !trimmed.contains('\n') &&
            !trimmed.contains(' ') &&
            (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true))

        if (looksLikeSingleUrl) {
            val newNote = CapsuleNote(
                title = "网络速存胶囊",
                starCount = 2,
                tags = (tags + "速存").distinct(),
                blocks = emptyList()
            )
            _uiState.update { state ->
                state.copy(
                    notes = sortNotes(listOf(newNote) + state.notes),
                    activeNoteId = newNote.id,
                    screenTransitionIndex = state.screenTransitionIndex + 1
                )
            }
            viewModelScope.launch {
                repository.saveNote(newNote)
                addWebUrl(trimmed)
            }
            return
        }

        val quickNote = CapsuleNote(
            title = autoTitle,
            starCount = 1, // 1-Star: Daily Flash Thought
            tags = (tags + "闪念").distinct(),
            blocks = listOf(NoteBlock(type = BlockType.TEXT, text = trimmed))
        )
        _uiState.update { state ->
            state.copy(
                notes = sortNotes(listOf(quickNote) + state.notes),
                toastMessage = "⚡ 一星闪念已发射入胶囊！"
            )
        }
        viewModelScope.launch { repository.saveNote(quickNote) }
    }

    fun openRandomReviewNote() {
        val all = _uiState.value.notes
        if (all.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "还没有可回顾的胶囊笔记") }
            return
        }
        val picked = all.random()
        _uiState.update {
            it.copy(
                activeNoteId = picked.id,
                screenTransitionIndex = it.screenTransitionIndex + 1,
                toastMessage = "🎲 精神时光屋随机回顾：${picked.title.ifBlank { "未命名胶囊" }}"
            )
        }
    }

    fun openOrCreateNoteByTitle(targetTitle: String) {
        val clean = targetTitle.trim()
        if (clean.isEmpty()) return
        val existing = _uiState.value.notes.firstOrNull { it.title.equals(clean, ignoreCase = true) }
        if (existing != null) {
            _uiState.update {
                it.copy(
                    activeNoteId = existing.id,
                    screenTransitionIndex = it.screenTransitionIndex + 1
                )
            }
        } else {
            val created = CapsuleNote(
                title = clean,
                starCount = 4,
                tags = listOf("双链新建"),
                blocks = listOf(NoteBlock(type = BlockType.TEXT, text = ""))
            )
            _uiState.update { state ->
                state.copy(
                    notes = sortNotes(listOf(created) + state.notes),
                    activeNoteId = created.id,
                    screenTransitionIndex = state.screenTransitionIndex + 1,
                    toastMessage = "已通过双链新建胶囊：$clean"
                )
            }
            viewModelScope.launch { repository.saveNote(created) }
        }
    }

    fun handleSharedText(sharedText: String, subject: String?) {
        val trimmed = sharedText.trim()
        if (trimmed.isEmpty()) return

        val urlRegex = Regex("https?://\\S+")
        val foundUrl = urlRegex.find(trimmed)?.value
        val tags = (KnowledgeGraphEngine.extractInlineHashtags(trimmed) + "外部分享").distinct()
        val title = subject?.trim()?.takeIf { it.isNotEmpty() }
            ?: trimmed.lines().firstOrNull()?.take(28)?.ifBlank { "外部分享胶囊" }
            ?: "外部分享胶囊"

        val blocks = mutableListOf<NoteBlock>()
        if (foundUrl == null || trimmed != foundUrl) {
            blocks.add(NoteBlock(type = BlockType.TEXT, text = trimmed))
        }

        val note = CapsuleNote(
            title = title,
            starCount = 3,
            tags = tags,
            blocks = blocks.ifEmpty { listOf(NoteBlock(type = BlockType.TEXT, text = trimmed)) }
        )

        _uiState.update { state ->
            state.copy(
                notes = sortNotes(listOf(note) + state.notes),
                activeNoteId = note.id,
                screenTransitionIndex = state.screenTransitionIndex + 1,
                toastMessage = "已接收外部分享内容！"
            )
        }
        viewModelScope.launch {
            repository.saveNote(note)
            if (foundUrl != null) {
                addWebUrl(foundUrl)
            }
        }
    }

    fun handleSharedUris(uris: List<Uri>, subject: String?) {
        if (uris.isEmpty()) return
        val note = CapsuleNote(
            title = subject?.trim()?.takeIf { it.isNotEmpty() } ?: "分享文件胶囊",
            starCount = 3,
            tags = listOf("外部分享"),
            blocks = emptyList()
        )
        _uiState.update { state ->
            state.copy(
                notes = sortNotes(listOf(note) + state.notes),
                activeNoteId = note.id,
                screenTransitionIndex = state.screenTransitionIndex + 1
            )
        }
        viewModelScope.launch {
            repository.saveNote(note)
            uris.forEach { uri ->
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
                updateNoteById(note.id) { n -> n.copy(blocks = n.blocks + block) }
            }
            _uiState.update { it.copy(toastMessage = "已接收 ${uris.size} 个分享文件！") }
        }
    }

    fun openNote(noteId: String) {
        _uiState.update {
            it.copy(
                activeNoteId = noteId,
                screenTransitionIndex = it.screenTransitionIndex + 1
            )
        }
    }

    fun closeEditor() {
        _uiState.update {
            it.copy(
                activeNoteId = null,
                screenTransitionIndex = it.screenTransitionIndex + 1
            )
        }
    }

    fun deleteNote(noteId: String) {
        _uiState.update { state ->
            state.copy(
                notes = state.notes.filterNot { it.id == noteId },
                activeNoteId = if (state.activeNoteId == noteId) null else state.activeNoteId,
                screenTransitionIndex = state.screenTransitionIndex + 1,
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
        val clamped = stars.coerceIn(1, 7)
        updateNoteById(id) { it.copy(starCount = clamped) }
        if (clamped == 7) {
            _uiState.update { it.copy(screenTransitionIndex = 1, toastMessage = "🐉 已升级为七星球·神龙必达！召唤神龙背景！") }
        }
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

    fun addTextBlock() = appendBlock(NoteBlock(type = BlockType.TEXT))

    fun addChecklistBlock() = appendBlock(
        NoteBlock(
            type = BlockType.CHECKLIST,
            displayName = "行动清单",
            checklistItems = listOf(ChecklistItem(text = ""))
        )
    )

    fun addToggleBlock() = appendBlock(
        NoteBlock(
            type = BlockType.TOGGLE,
            displayName = "折叠标题（点击展开）",
            text = ""
        )
    )

    fun addCalloutBlock() = appendBlock(
        NoteBlock(
            type = BlockType.CALLOUT,
            displayName = "关键洞察",
            text = ""
        )
    )

    fun addCodeBlock() = appendBlock(
        NoteBlock(
            type = BlockType.CODE,
            displayName = "kotlin",
            text = ""
        )
    )

    private fun appendBlock(block: NoteBlock) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note -> note.copy(blocks = note.blocks + block) }
    }

    fun updateBlockText(blockId: String, text: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { if (it.id == blockId) it.copy(text = text) else it })
        }
    }

    fun updateBlockDisplayName(blockId: String, displayName: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { if (it.id == blockId) it.copy(displayName = displayName) else it })
        }
    }

    fun addChecklistItem(blockId: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { block ->
                if (block.id == blockId) {
                    block.copy(checklistItems = block.checklistItems + ChecklistItem(text = ""))
                } else block
            })
        }
    }

    fun toggleChecklistItem(blockId: String, itemId: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { block ->
                if (block.id == blockId) {
                    block.copy(checklistItems = block.checklistItems.map { item ->
                        if (item.id == itemId) item.copy(checked = !item.checked) else item
                    })
                } else block
            })
        }
    }

    fun updateChecklistItemText(blockId: String, itemId: String, text: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { block ->
                if (block.id == blockId) {
                    block.copy(checklistItems = block.checklistItems.map { item ->
                        if (item.id == itemId) item.copy(text = text) else item
                    })
                } else block
            })
        }
    }

    fun deleteChecklistItem(blockId: String, itemId: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { block ->
                if (block.id == blockId) {
                    val left = block.checklistItems.filterNot { it.id == itemId }
                    block.copy(checklistItems = left.ifEmpty { listOf(ChecklistItem(text = "")) })
                } else block
            })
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

    fun exportActiveNoteAsMarkdown() {
        val note = _uiState.value.activeNote ?: return
        repository.shareMarkdownExport(note).onFailure { err ->
            _uiState.update { it.copy(toastMessage = "导出失败：${err.localizedMessage ?: ""}") }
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
