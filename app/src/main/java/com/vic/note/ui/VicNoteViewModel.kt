package com.vic.note.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vic.note.data.BackdropConfig
import com.vic.note.data.BackdropStore
import com.vic.note.data.CapsuleRepository
import com.vic.note.data.DayActivity
import com.vic.note.data.DeepSeekAiClient
import com.vic.note.data.DeepSeekAiLogic
import com.vic.note.data.DeepSeekConfig
import com.vic.note.data.DeepSeekReply
import com.vic.note.data.DeepSeekSettingsStore
import com.vic.note.data.EasyNotesPrefs
import com.vic.note.data.EasyNotesStore
import com.vic.note.data.ExportFormat
import com.vic.note.data.KnowledgeGraphEngine
import com.vic.note.data.MediaClassifier
import com.vic.note.data.MemoryProfile
import com.vic.note.data.MindMapEngine
import com.vic.note.data.NoteExportEngine
import com.vic.note.data.NoteTemplateType
import com.vic.note.data.PinCrypto
import com.vic.note.data.ReminderScheduler
import com.vic.note.data.StorageLimitTier
import com.vic.note.data.StorageMetrics
import com.vic.note.data.StorageSettings
import com.vic.note.data.StorageSettingsStore
import com.vic.note.data.VaultBackupEngine
import com.vic.note.data.VaultMediaCategory
import com.vic.note.data.VaultMediaItem
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.ChecklistItem
import com.vic.note.model.DrawingStroke
import com.vic.note.model.MindMapNode
import com.vic.note.model.NoteBlock
import com.vic.note.model.NoteSortMode
import com.vic.note.ui.components.DragonFighterTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class MainTab(val label: String) {
    CAPSULES("胶囊"),
    RADAR("雷达"),
    TRAINING("修炼"),
    SHENRON("神龙")
}

data class PinPromptState(
    val noteId: String,
    val purpose: PinPromptPurpose,
    val error: String? = null
)

enum class PinPromptPurpose {
    UNLOCK_TO_OPEN,
    ENABLE_LOCK,
    DISABLE_LOCK,
    UNLOCK_TO_EXPORT,
    UNLOCK_TO_TRASH,
    CHANGE_PIN_VERIFY_OLD,
    CHANGE_PIN_SET_NEW
}

data class VicNoteUiState(
    val notes: List<CapsuleNote> = emptyList(),
    val selectedTab: MainTab = MainTab.CAPSULES,
    val selectedCategory: String? = null,
    val easyPrefs: EasyNotesPrefs = EasyNotesPrefs(),
    val pinPrompt: PinPromptState? = null,
    val pendingExportNoteId: String? = null,
    val activeNoteId: String? = null,
    val noteBackStack: List<String> = emptyList(),
    val searchQuery: String = "",
    val radarStarFilter: Int? = null,
    val radarTagFilter: String? = null,
    val radarMediaFilter: VaultMediaCategory? = null,
    val focusRadarSearchNonce: Int = 0,
    val sortMode: NoteSortMode = NoteSortMode.UPDATED_DESC,
    val randomReviewNoteId: String? = null,
    val darkTheme: Boolean = false,
    val backdropConfig: BackdropConfig = BackdropConfig(),
    val storageSettings: StorageSettings = StorageSettings(),
    val storageMetrics: StorageMetrics = StorageMetrics(),
    val deepSeekConfig: DeepSeekConfig = DeepSeekConfig(),
    val aiIncludeImages: Boolean = true,
    val aiLoading: Boolean = false,
    val aiLatestReply: DeepSeekReply? = null,
    val aiErrorMessage: String? = null,
    val aiTestStatus: String? = null,
    val hasUnsavedChanges: Boolean = false,
    val screenTransitionIndex: Int = 0,
    val busyMessage: String? = null,
    val toastMessage: String? = null
) {
    val activeNote: CapsuleNote?
        get() = notes.firstOrNull { it.id == activeNoteId && !it.isTrashed }

    val activeNotes: List<CapsuleNote>
        get() = notes.filterNot { it.isTrashed }

    val trashedNotes: List<CapsuleNote>
        get() = notes.filter { it.isTrashed }.sortedByDescending { it.trashedAtMillis ?: 0L }

    val homeNotes: List<CapsuleNote>
        get() {
            val base = if (selectedCategory == null) activeNotes else activeNotes.filter { it.category == selectedCategory }
            return applySort(base, sortMode)
        }

    val radarFilteredNotes: List<CapsuleNote>
        get() {
            val base = activeNotes.filter { note ->
                val matchesTextAndStar = MediaClassifier.matchesQuery(note, searchQuery, radarStarFilter)
                val matchesTag = radarTagFilter == null || (!note.locked && note.tags.any { it.equals(radarTagFilter, ignoreCase = true) })
                matchesTextAndStar && matchesTag
            }
            return applySort(base, sortMode)
        }

    val hasActiveRadarFilter: Boolean
        get() = searchQuery.isNotBlank() || radarStarFilter != null || radarTagFilter != null || radarMediaFilter != null

    val radarMediaItems: List<VaultMediaItem>
        get() = KnowledgeGraphEngine.collectVaultMedia(activeNotes, radarMediaFilter, includeLocked = false)

    val allTagsWithCount: List<Pair<String, Int>>
        get() = KnowledgeGraphEngine.collectAllTagsWithCount(activeNotes)

    val powerLevel: Int
        get() = KnowledgeGraphEngine.calculatePowerLevel(activeNotes)

    val activityHeatmap: List<DayActivity>
        get() = KnowledgeGraphEngine.buildActivityHeatmap(activeNotes, days = 28)

    val randomReviewNote: CapsuleNote?
        get() = activeNotes.firstOrNull { it.id == randomReviewNoteId } ?: activeNotes.firstOrNull()

    val activeOutgoingLinks: List<String>
        get() = activeNote?.let { KnowledgeGraphEngine.extractWikiLinks(it) }.orEmpty()

    val activeBacklinks: List<CapsuleNote>
        get() = activeNote?.let { KnowledgeGraphEngine.findBacklinks(it, activeNotes) }.orEmpty()

    val activeNoteVisualCount: Int
        get() = activeNote?.let { DeepSeekAiLogic.countVisualBlocks(it) } ?: 0

    /**
     * Context-aware Dragon Ball character wallpaper selection:
     * - Each main tab has an iconic home character vibe while rotating cleanly across transitions.
     * - 7-Star notes summon Shenron immediately when opened.
     */
    val activeFighter: DragonFighterTheme
        get() {
            if (!backdropConfig.autoRotateOnScreenChange && backdropConfig.lockedFighterName != null) {
                DragonFighterTheme.entries.firstOrNull { it.name == backdropConfig.lockedFighterName }?.let { return it }
            }
            val note = activeNote
            if (note != null) {
                if (note.starCount == 7 && screenTransitionIndex % 2 == 1) {
                    return DragonFighterTheme.SHENRON
                }
                val fighters = DragonFighterTheme.entries
                return fighters[Math.floorMod(screenTransitionIndex, fighters.size)]
            }
            return when (selectedTab) {
                MainTab.CAPSULES -> {
                    val homePair = listOf(DragonFighterTheme.GOKU, DragonFighterTheme.VEGETA)
                    homePair[Math.floorMod(screenTransitionIndex, homePair.size)]
                }
                MainTab.RADAR -> DragonFighterTheme.BULMA
                MainTab.TRAINING -> {
                    val trainTrio = listOf(DragonFighterTheme.PICCOLO, DragonFighterTheme.GOHAN, DragonFighterTheme.TRUNKS)
                    trainTrio[Math.floorMod(screenTransitionIndex, trainTrio.size)]
                }
                MainTab.SHENRON -> DragonFighterTheme.SHENRON
            }
        }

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

    private fun applySort(list: List<CapsuleNote>, mode: NoteSortMode): List<CapsuleNote> {
        return when (mode) {
            NoteSortMode.UPDATED_DESC -> list.sortedWith(
                compareByDescending<CapsuleNote> { it.pinned }.thenByDescending { it.updatedAt }
            )
            NoteSortMode.IMPORTANCE_DESC -> list.sortedWith(
                compareByDescending<CapsuleNote> { it.pinned }
                    .thenByDescending { it.starCount }
                    .thenByDescending { it.updatedAt }
            )
        }
    }
}

class VicNoteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CapsuleRepository(application.applicationContext)
    private val backdropStore = BackdropStore(application.applicationContext)
    private val storageStore = StorageSettingsStore(application.applicationContext)
    private val easyStore = EasyNotesStore(application.applicationContext)
    private val deepSeekStore = DeepSeekSettingsStore(application.applicationContext)
    private val deepSeekClient = DeepSeekAiClient(application.applicationContext)
    private val exportEngine = NoteExportEngine(application.applicationContext)
    private val backupEngine = VaultBackupEngine(application.applicationContext)
    private val pendingSaveJobs = ConcurrentHashMap<String, Job>()

    private val _uiState = MutableStateFlow(VicNoteUiState())
    val uiState: StateFlow<VicNoteUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedNotes = repository.loadAllNotes()
            val loadedBackdrop = backdropStore.load()
            val loadedStorage = storageStore.load()
            val loadedEasy = easyStore.load()
            val loadedDeepSeek = deepSeekStore.load()
            val metrics = storageStore.measureMetrics()
            val restoredSort = runCatching { NoteSortMode.valueOf(loadedEasy.sortModeName) }
                .getOrDefault(NoteSortMode.UPDATED_DESC)
            val activeOnly = loadedNotes.filterNot { it.isTrashed }
            ReminderScheduler.rescheduleActiveReminders(getApplication(), loadedNotes)
            _uiState.update {
                it.copy(
                    notes = loadedNotes,
                    randomReviewNoteId = activeOnly.randomOrNull()?.id,
                    backdropConfig = loadedBackdrop,
                    storageSettings = loadedStorage,
                    easyPrefs = loadedEasy,
                    deepSeekConfig = loadedDeepSeek,
                    darkTheme = loadedEasy.darkTheme,
                    sortMode = restoredSort,
                    storageMetrics = metrics
                )
            }
        }
    }

    fun selectCategory(category: String?) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                screenTransitionIndex = it.screenTransitionIndex + 1
            )
        }
    }

    fun toggleMasonryGrid() {
        val next = _uiState.value.easyPrefs.copy(isMasonryGrid = !_uiState.value.easyPrefs.isMasonryGrid)
        _uiState.update {
            it.copy(
                easyPrefs = next,
                toastMessage = if (next.isMasonryGrid) "已切换：Easy Notes 双列瀑布流" else "已切换：清爽单列视图"
            )
        }
        viewModelScope.launch { easyStore.save(next) }
    }

    fun addCustomCategory(raw: String) {
        val clean = raw.trim().take(12)
        if (clean.isEmpty()) return
        val current = _uiState.value.easyPrefs
        if (clean in current.categories) return
        val next = current.copy(categories = current.categories + clean)
        _uiState.update { it.copy(easyPrefs = next, selectedCategory = clean, toastMessage = "已创建分类：$clean") }
        viewModelScope.launch { easyStore.save(next) }
    }

    fun deleteCustomCategory(cat: String) {
        val current = _uiState.value.easyPrefs
        val nextCats = current.categories.filterNot { it == cat }
        val next = current.copy(categories = nextCats)
        _uiState.update {
            it.copy(
                easyPrefs = next,
                selectedCategory = if (it.selectedCategory == cat) null else it.selectedCategory
            )
        }
        viewModelScope.launch { easyStore.save(next) }
    }

    fun updateActiveCategory(category: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { it.copy(category = category) }
    }

    fun updateActivePaperColor(colorId: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { it.copy(paperColorId = colorId) }
    }

    fun setActiveReminder(triggerAtMillis: Long) {
        val note = _uiState.value.activeNote ?: return
        updateNoteById(note.id) { it.copy(reminderAtMillis = triggerAtMillis) }
        ReminderScheduler.schedule(getApplication(), note.id, note.title, triggerAtMillis)
        _uiState.update { it.copy(toastMessage = "⏰ 胶囊闹钟提醒已设定！") }
    }

    fun clearActiveReminder() {
        val note = _uiState.value.activeNote ?: return
        updateNoteById(note.id) { it.copy(reminderAtMillis = null) }
        ReminderScheduler.cancel(getApplication(), note.id)
        _uiState.update { it.copy(toastMessage = "已取消该笔记提醒") }
    }

    fun addDrawingBlock() {
        appendBlock(NoteBlock(type = BlockType.DRAWING, displayName = "手写涂鸦"))
    }

    fun updateDrawingStrokes(blockId: String, strokes: List<DrawingStroke>) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { if (it.id == blockId) it.copy(drawingStrokes = strokes) else it })
        }
    }

    fun requestToggleLockForNote(noteId: String) {
        val note = _uiState.value.notes.firstOrNull { it.id == noteId } ?: return
        val purpose = if (note.locked) PinPromptPurpose.DISABLE_LOCK else PinPromptPurpose.ENABLE_LOCK
        _uiState.update { it.copy(pinPrompt = PinPromptState(noteId = noteId, purpose = purpose)) }
    }

    fun requestExportNote(noteId: String) {
        val note = _uiState.value.notes.firstOrNull { it.id == noteId } ?: return
        // Require PIN when exporting a locked note from outside the already-unlocked editor
        if (note.locked && _uiState.value.activeNoteId != noteId) {
            _uiState.update { it.copy(pinPrompt = PinPromptState(noteId = noteId, purpose = PinPromptPurpose.UNLOCK_TO_EXPORT)) }
        } else {
            _uiState.update { it.copy(pendingExportNoteId = noteId) }
        }
    }

    fun consumePendingExport() {
        _uiState.update { it.copy(pendingExportNoteId = null) }
    }

    fun requestMoveNoteToTrash(noteId: String) {
        val note = _uiState.value.notes.firstOrNull { it.id == noteId } ?: return
        if (note.locked && _uiState.value.activeNoteId != noteId) {
            _uiState.update { it.copy(pinPrompt = PinPromptState(noteId = noteId, purpose = PinPromptPurpose.UNLOCK_TO_TRASH)) }
        } else {
            moveNoteToTrashInternal(noteId)
        }
    }

    fun requestChangePin() {
        val hasPin = !_uiState.value.easyPrefs.pinHash.isNullOrBlank()
        val purpose = if (hasPin) PinPromptPurpose.CHANGE_PIN_VERIFY_OLD else PinPromptPurpose.CHANGE_PIN_SET_NEW
        _uiState.update { it.copy(pinPrompt = PinPromptState(noteId = "", purpose = purpose)) }
    }

    fun dismissPinPrompt() {
        _uiState.update { it.copy(pinPrompt = null) }
    }

    fun submitPin(pin: String) {
        val prompt = _uiState.value.pinPrompt ?: return
        val storedHash = _uiState.value.easyPrefs.pinHash

        if (storedHash.isNullOrBlank() || prompt.purpose == PinPromptPurpose.CHANGE_PIN_SET_NEW) {
            val newHash = PinCrypto.hashPin(pin)
            val nextPrefs = _uiState.value.easyPrefs.copy(pinHash = newHash)
            _uiState.update { it.copy(easyPrefs = nextPrefs, pinPrompt = null) }
            viewModelScope.launch { easyStore.save(nextPrefs) }
            if (prompt.purpose == PinPromptPurpose.ENABLE_LOCK && prompt.noteId.isNotBlank()) {
                updateNoteById(prompt.noteId, immediateSave = true) { it.copy(locked = true) }
                _uiState.update { it.copy(toastMessage = "🔒 密码已设好，这篇胶囊已加密上锁！") }
            } else {
                _uiState.update { it.copy(toastMessage = "🔒 4 位胶囊隐私密码已更新！") }
            }
            return
        }

        if (!PinCrypto.verifyPin(pin, storedHash)) {
            _uiState.update { it.copy(pinPrompt = prompt.copy(error = "密码不正确，请重试")) }
            return
        }

        if (prompt.purpose == PinPromptPurpose.CHANGE_PIN_VERIFY_OLD) {
            _uiState.update {
                it.copy(pinPrompt = PinPromptState(noteId = "", purpose = PinPromptPurpose.CHANGE_PIN_SET_NEW))
            }
            return
        }

        _uiState.update { it.copy(pinPrompt = null) }
        when (prompt.purpose) {
            PinPromptPurpose.UNLOCK_TO_OPEN -> openNoteInternal(prompt.noteId, pushCurrentToStack = false)
            PinPromptPurpose.ENABLE_LOCK -> {
                updateNoteById(prompt.noteId, immediateSave = true) { it.copy(locked = true) }
                _uiState.update { it.copy(toastMessage = "🔒 这篇胶囊已加密上锁！") }
            }
            PinPromptPurpose.DISABLE_LOCK -> {
                updateNoteById(prompt.noteId, immediateSave = true) { it.copy(locked = false) }
                _uiState.update { it.copy(toastMessage = "🔓 已解除该笔记密码锁") }
            }
            PinPromptPurpose.UNLOCK_TO_EXPORT -> {
                _uiState.update { it.copy(pendingExportNoteId = prompt.noteId) }
            }
            PinPromptPurpose.UNLOCK_TO_TRASH -> {
                moveNoteToTrashInternal(prompt.noteId)
            }
            PinPromptPurpose.CHANGE_PIN_VERIFY_OLD, PinPromptPurpose.CHANGE_PIN_SET_NEW -> Unit
        }
    }

    fun suggestedVaultBackupFileName(): String = backupEngine.suggestedBackupFileName()

    fun exportFullVaultBackup(targetUri: Uri) {
        viewModelScope.launch {
            flushAllPendingSaves()
            _uiState.update { it.copy(busyMessage = "正在打包整库笔记与附件备份...") }
            val state = _uiState.value
            val res = backupEngine.exportFullVaultToUri(state.notes, state.easyPrefs, targetUri)
            res.onSuccess { count ->
                _uiState.update {
                    it.copy(
                        busyMessage = null,
                        toastMessage = "✅ 整库备份成功！已完整打包 $count 颗胶囊与托管附件"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        busyMessage = null,
                        toastMessage = "整库备份失败：${err.localizedMessage ?: ""}"
                    )
                }
            }
        }
    }

    fun restoreFullVaultBackup(sourceUri: Uri) {
        viewModelScope.launch {
            flushAllPendingSaves()
            _uiState.update { it.copy(busyMessage = "正在智能合并恢复备份胶囊...") }
            val state = _uiState.value
            val res = backupEngine.restoreVaultFromUri(sourceUri, state.notes, state.easyPrefs)
            res.onSuccess { (summary, data) ->
                val (mergedNotes, mergedPrefs) = data
                easyStore.save(mergedPrefs)
                ReminderScheduler.rescheduleActiveReminders(getApplication(), mergedNotes)
                val metrics = storageStore.measureMetrics()
                _uiState.update {
                    it.copy(
                        notes = sortNotes(mergedNotes),
                        easyPrefs = mergedPrefs,
                        storageMetrics = metrics,
                        busyMessage = null,
                        toastMessage = "✅ 恢复完成：新增 ${summary.importedNewCount} 篇 · 更新 ${summary.updatedCount} 篇 · 附件 ${summary.restoredAttachments} 个"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        busyMessage = null,
                        toastMessage = "恢复失败：${err.localizedMessage ?: "备份文件无效"}"
                    )
                }
            }
        }
    }

    fun saveDeepSeekConfig(config: DeepSeekConfig) {
        _uiState.update {
            it.copy(
                deepSeekConfig = config,
                aiErrorMessage = null,
                toastMessage = if (config.isConfigured) "✅ DeepSeek API 配置已保存到本机" else "已清空 DeepSeek API Key"
            )
        }
        viewModelScope.launch { deepSeekStore.save(config) }
    }

    fun testDeepSeekConnection(config: DeepSeekConfig) {
        viewModelScope.launch {
            _uiState.update { it.copy(aiLoading = true, aiTestStatus = null, aiErrorMessage = null) }
            val res = deepSeekClient.testConnection(config)
            res.onSuccess { reply ->
                val status = "✅ 连通成功！模型 ${reply.modelUsed} 响应耗时 ${reply.elapsedMs}ms"
                _uiState.update {
                    it.copy(
                        aiLoading = false,
                        aiTestStatus = status,
                        toastMessage = status
                    )
                }
            }.onFailure { err ->
                val msg = "❌ 连接失败：${err.localizedMessage ?: "请检查网络或 API Key"}"
                _uiState.update {
                    it.copy(
                        aiLoading = false,
                        aiTestStatus = msg,
                        aiErrorMessage = msg
                    )
                }
            }
        }
    }

    fun setAiIncludeImages(enabled: Boolean) {
        _uiState.update { it.copy(aiIncludeImages = enabled) }
    }

    fun runDeepSeekOnActiveNote(instruction: String) {
        val note = _uiState.value.activeNote ?: return
        val cfg = _uiState.value.deepSeekConfig
        val includeImages = _uiState.value.aiIncludeImages
        viewModelScope.launch {
            _uiState.update { it.copy(aiLoading = true, aiErrorMessage = null) }
            val res = deepSeekClient.askWithNoteContext(
                config = cfg,
                note = note,
                instruction = instruction,
                includeImages = includeImages
            )
            res.onSuccess { reply ->
                _uiState.update {
                    it.copy(
                        aiLoading = false,
                        aiLatestReply = reply,
                        aiErrorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        aiLoading = false,
                        aiErrorMessage = err.localizedMessage ?: "DeepSeek 请求失败"
                    )
                }
            }
        }
    }

    fun insertAiTextAsBlock(content: String) {
        appendBlock(NoteBlock(type = BlockType.TEXT, text = content.trim()))
        _uiState.update { it.copy(toastMessage = "✨ 已将 DeepSeek 回复插入正文块") }
    }

    fun insertAiTextAsCallout(content: String) {
        appendBlock(
            NoteBlock(
                type = BlockType.CALLOUT,
                displayName = "DeepSeek AI 提炼",
                text = content.trim()
            )
        )
        _uiState.update { it.copy(toastMessage = "✨ 已将 DeepSeek 提炼插入高亮块") }
    }

    fun insertAiTextAsMindMap(content: String) {
        val title = _uiState.value.activeNote?.title.orEmpty().ifBlank { "DeepSeek 脑图" }
        val root = DeepSeekAiLogic.extractMindMapRoot(title, content)
        appendBlock(
            NoteBlock(
                type = BlockType.MINDMAP,
                displayName = root.label,
                mindMapRoot = root
            )
        )
        _uiState.update { it.copy(toastMessage = "🧠 已将 DeepSeek 大纲转为可编辑思维导图！") }
    }

    fun insertAiTextAsChecklist(content: String) {
        val items = DeepSeekAiLogic.extractChecklistItems(content)
        appendBlock(
            NoteBlock(
                type = BlockType.CHECKLIST,
                displayName = "DeepSeek 提取待办",
                checklistItems = items
            )
        )
        _uiState.update { it.copy(toastMessage = "✅ 已将 DeepSeek 行动项转为待办清单（${items.size} 条）") }
    }

    fun clearAiSessionState() {
        _uiState.update { it.copy(aiLatestReply = null, aiErrorMessage = null) }
    }

    fun refreshStorageMetrics() {
        viewModelScope.launch {
            val metrics = storageStore.measureMetrics()
            _uiState.update { it.copy(storageMetrics = metrics) }
        }
    }

    fun setStorageLimitTier(tier: StorageLimitTier) {
        val next = _uiState.value.storageSettings.copy(limitTier = tier)
        _uiState.update { it.copy(storageSettings = next, toastMessage = "存储策略已设为：${tier.label}") }
        viewModelScope.launch { storageStore.save(next) }
    }

    fun setMemoryProfile(profile: MemoryProfile) {
        val next = _uiState.value.storageSettings.copy(memoryProfile = profile)
        _uiState.update { it.copy(storageSettings = next, toastMessage = "内存策略已切换：${profile.label}") }
        viewModelScope.launch { storageStore.save(next) }
    }

    fun clearTemporaryCache() {
        viewModelScope.launch {
            val freed = storageStore.clearTempCache()
            val metrics = storageStore.measureMetrics()
            val freedText = MediaClassifier.formatFileSize(freed).ifBlank { "0 B" }
            _uiState.update {
                it.copy(
                    storageMetrics = metrics,
                    toastMessage = "已清理临时缓存，释放 $freedText（正式笔记 100% 完好）"
                )
            }
        }
    }

    /** Explicit manual save button with instant disk flush + limit check + feedback. */
    fun saveActiveNoteExplicitly() {
        val note = _uiState.value.activeNote ?: return
        pendingSaveJobs.remove(note.id)?.cancel()
        viewModelScope.launch {
            repository.saveNote(note)
            val metrics = storageStore.measureMetrics()
            val limitBytes = _uiState.value.storageSettings.limitTier.maxBytes
            val overLimitWarning = if (limitBytes != null && metrics.totalAppUsedBytes > limitBytes) {
                "（提醒：已超过设定的 ${_uiState.value.storageSettings.limitTier.label}）"
            } else ""
            _uiState.update {
                it.copy(
                    hasUnsavedChanges = false,
                    storageMetrics = metrics,
                    toastMessage = "✅ 已安全保存到本机$overLimitWarning"
                )
            }
        }
    }

    fun duplicateActiveNote() {
        val source = _uiState.value.activeNote ?: return
        val now = System.currentTimeMillis()
        val copyTitle = if (source.title.isBlank()) "未命名胶囊 (副本)" else "${source.title} (副本)"
        val duplicated = source.copy(
            id = UUID.randomUUID().toString(),
            title = copyTitle,
            pinned = false,
            locked = false,
            reminderAtMillis = null,
            trashedAtMillis = null,
            blocks = source.blocks.map { it.copy(id = UUID.randomUUID().toString(), localCachedPath = "") },
            createdAt = now,
            updatedAt = now
        )
        _uiState.update { state ->
            state.copy(
                notes = sortNotes(listOf(duplicated) + state.notes),
                activeNoteId = duplicated.id,
                hasUnsavedChanges = false,
                toastMessage = "📋 已创建胶囊副本：$copyTitle"
            )
        }
        viewModelScope.launch { repository.saveNote(duplicated) }
    }

    fun suggestedExportFileName(note: CapsuleNote, format: ExportFormat): String =
        exportEngine.suggestedFileName(note, format)

    fun exportNoteShare(noteId: String, format: ExportFormat) {
        val note = _uiState.value.notes.firstOrNull { it.id == noteId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(busyMessage = "正在生成 ${format.label}...") }
            val res = exportEngine.exportToCacheAndShare(note, format)
            res.onSuccess {
                _uiState.update { it.copy(busyMessage = null, toastMessage = "已生成 ${format.label}") }
            }.onFailure { err ->
                _uiState.update { it.copy(busyMessage = null, toastMessage = "导出失败：${err.localizedMessage ?: ""}") }
            }
        }
    }

    fun exportNoteToUri(noteId: String, format: ExportFormat, targetUri: Uri) {
        val note = _uiState.value.notes.firstOrNull { it.id == noteId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(busyMessage = "正在写入 ${format.label} 到手机...") }
            val res = exportEngine.exportToUri(note, format, targetUri)
            res.onSuccess {
                _uiState.update { it.copy(busyMessage = null, toastMessage = "✅ 已成功导出保存为 ${format.extension.uppercase()}！") }
            }.onFailure { err ->
                _uiState.update { it.copy(busyMessage = null, toastMessage = "保存失败：${err.localizedMessage ?: ""}") }
            }
        }
    }

    fun addMindMapBlock() {
        val activeTitle = _uiState.value.activeNote?.title.orEmpty().ifBlank { "中心主题" }
        appendBlock(
            NoteBlock(
                type = BlockType.MINDMAP,
                displayName = activeTitle,
                mindMapRoot = MindMapEngine.createDefaultRoot(activeTitle)
            )
        )
    }

    fun generatePanoramicMindMapForActiveNote() {
        val note = _uiState.value.activeNote ?: return
        val overview = MindMapEngine.buildOverviewFromNote(note)
        appendBlock(
            NoteBlock(
                type = BlockType.MINDMAP,
                displayName = "全景脑图：${overview.label}",
                mindMapRoot = overview
            )
        )
        _uiState.update { it.copy(toastMessage = "🧠 已根据当前笔记一键生成全景思维导图！") }
    }

    fun updateMindMapRoot(blockId: String, newRoot: MindMapNode) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { note ->
            note.copy(blocks = note.blocks.map { block ->
                if (block.id == blockId) {
                    block.copy(displayName = newRoot.label, mindMapRoot = newRoot)
                } else block
            })
        }
    }

    fun selectTab(tab: MainTab) {
        flushActiveNoteSaveAsync()
        _uiState.update { state ->
            val nextIdx = if (state.selectedTab != tab) state.screenTransitionIndex + 1 else state.screenTransitionIndex
            state.copy(
                selectedTab = tab,
                activeNoteId = null,
                noteBackStack = emptyList(),
                hasUnsavedChanges = false,
                screenTransitionIndex = nextIdx
            )
        }
        if (tab == MainTab.SHENRON) {
            refreshStorageMetrics()
        }
    }

    fun jumpToRadarSearch() {
        _uiState.update { state ->
            state.copy(
                selectedTab = MainTab.RADAR,
                activeNoteId = null,
                noteBackStack = emptyList(),
                focusRadarSearchNonce = state.focusRadarSearchNonce + 1,
                screenTransitionIndex = state.screenTransitionIndex + 1
            )
        }
    }

    fun setSortMode(mode: NoteSortMode) {
        val nextPrefs = _uiState.value.easyPrefs.copy(sortModeName = mode.name)
        _uiState.update {
            it.copy(
                sortMode = mode,
                easyPrefs = nextPrefs,
                toastMessage = "排序已切换：${mode.label}"
            )
        }
        viewModelScope.launch { easyStore.save(nextPrefs) }
    }

    fun toggleDarkTheme() {
        val nextDark = !_uiState.value.darkTheme
        val nextPrefs = _uiState.value.easyPrefs.copy(darkTheme = nextDark)
        _uiState.update {
            it.copy(
                darkTheme = nextDark,
                easyPrefs = nextPrefs,
                screenTransitionIndex = it.screenTransitionIndex + 1
            )
        }
        viewModelScope.launch { easyStore.save(nextPrefs) }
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
        it.copy(opacity = opacity.coerceIn(0.08f, 0.85f))
    }

    fun cycleCharacterNow() {
        _uiState.update { state ->
            val nextState = state.copy(
                screenTransitionIndex = state.screenTransitionIndex + 1,
                backdropConfig = state.backdropConfig.copy(autoRotateOnScreenChange = true)
            )
            nextState.copy(
                toastMessage = if (nextState.backdropConfig.customWallpaperPaths.isNotEmpty()) {
                    "已切换下一张相册龙珠壁纸"
                } else {
                    "当前守护战士：${nextState.activeFighter.displayName}"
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
                        toastMessage = "已导入 ${imported.size} 张高清壁纸，切屏自动轮换！"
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

    fun setRadarStarFilter(star: Int?) {
        _uiState.update { state ->
            state.copy(
                radarStarFilter = if (state.radarStarFilter == star) null else star,
                radarMediaFilter = null,
                screenTransitionIndex = state.screenTransitionIndex + 1
            )
        }
    }

    fun setRadarTagFilter(tag: String?) {
        _uiState.update { state ->
            state.copy(
                radarTagFilter = if (state.radarTagFilter == tag) null else tag,
                radarMediaFilter = null
            )
        }
    }

    fun setRadarMediaFilter(category: VaultMediaCategory?) {
        _uiState.update { state ->
            state.copy(
                radarMediaFilter = if (state.radarMediaFilter == category) null else category,
                radarStarFilter = null,
                radarTagFilter = null
            )
        }
    }

    fun clearAllRadarFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                radarStarFilter = null,
                radarTagFilter = null,
                radarMediaFilter = null
            )
        }
    }

    fun rerollRandomReview() {
        val all = _uiState.value.activeNotes
        if (all.size <= 1) return
        val current = _uiState.value.randomReviewNoteId
        val next = all.filterNot { it.id == current }.randomOrNull() ?: all.first()
        _uiState.update {
            it.copy(
                randomReviewNoteId = next.id,
                screenTransitionIndex = it.screenTransitionIndex + 1
            )
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun createNoteFromTemplate(template: NoteTemplateType) {
        val activeCat = _uiState.value.selectedCategory ?: _uiState.value.easyPrefs.categories.firstOrNull() ?: "灵感"
        val note = KnowledgeGraphEngine.createFromTemplate(template).copy(category = activeCat)
        _uiState.update { state ->
            state.copy(
                notes = sortNotes(listOf(note) + state.notes),
                activeNoteId = note.id,
                noteBackStack = emptyList(),
                hasUnsavedChanges = false,
                screenTransitionIndex = state.screenTransitionIndex + 1
            )
        }
        viewModelScope.launch { repository.saveNote(note) }
    }

    fun createNoteWithLocalUri(uri: Uri) {
        val note = CapsuleNote(
            title = "文件胶囊",
            starCount = 3,
            tags = listOf("速存"),
            blocks = emptyList()
        )
        _uiState.update { state ->
            state.copy(
                notes = sortNotes(listOf(note) + state.notes),
                activeNoteId = note.id,
                noteBackStack = emptyList(),
                screenTransitionIndex = state.screenTransitionIndex + 1
            )
        }
        viewModelScope.launch {
            repository.saveNote(note)
            addLocalUri(uri)
        }
    }

    fun openOrCreateTodayDailyNote() {
        val todayTitle = KnowledgeGraphEngine.todayDateTitle()
        val existing = _uiState.value.activeNotes.firstOrNull { it.title.equals(todayTitle, ignoreCase = true) }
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

        val activeCat = _uiState.value.selectedCategory ?: _uiState.value.easyPrefs.categories.firstOrNull() ?: "灵感"
        if (looksLikeSingleUrl) {
            val newNote = CapsuleNote(
                title = "网络速存胶囊",
                starCount = 2,
                category = activeCat,
                tags = (tags + "速存").distinct(),
                blocks = emptyList()
            )
            _uiState.update { state ->
                state.copy(
                    notes = sortNotes(listOf(newNote) + state.notes),
                    activeNoteId = newNote.id,
                    noteBackStack = emptyList(),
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
            starCount = 1,
            category = activeCat,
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

    fun openOrCreateNoteByTitle(targetTitle: String) {
        val clean = targetTitle.trim()
        if (clean.isEmpty()) return
        val existing = _uiState.value.activeNotes.firstOrNull { it.title.equals(clean, ignoreCase = true) }
        if (existing != null) {
            openNote(existing.id, pushCurrentToStack = true)
        } else {
            val created = CapsuleNote(
                title = clean,
                starCount = 4,
                tags = listOf("双链新建"),
                blocks = listOf(NoteBlock(type = BlockType.TEXT, text = ""))
            )
            _uiState.update { state ->
                val nextStack = state.activeNoteId?.let { state.noteBackStack + it } ?: state.noteBackStack
                state.copy(
                    notes = sortNotes(listOf(created) + state.notes),
                    activeNoteId = created.id,
                    noteBackStack = nextStack,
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
                noteBackStack = emptyList(),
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
                noteBackStack = emptyList(),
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

    fun openNote(noteId: String, pushCurrentToStack: Boolean = false) {
        val target = _uiState.value.notes.firstOrNull { it.id == noteId } ?: return
        if (target.locked) {
            _uiState.update { it.copy(pinPrompt = PinPromptState(noteId = noteId, purpose = PinPromptPurpose.UNLOCK_TO_OPEN)) }
            return
        }
        openNoteInternal(noteId, pushCurrentToStack)
    }

    private fun openNoteInternal(noteId: String, pushCurrentToStack: Boolean) {
        _uiState.update { state ->
            val nextStack = if (pushCurrentToStack && state.activeNoteId != null && state.activeNoteId != noteId) {
                state.noteBackStack + state.activeNoteId
            } else {
                emptyList()
            }
            state.copy(
                activeNoteId = noteId,
                noteBackStack = nextStack,
                hasUnsavedChanges = false,
                aiLatestReply = null,
                aiErrorMessage = null,
                screenTransitionIndex = state.screenTransitionIndex + 1
            )
        }
    }

    fun navigateBackFromEditor() {
        flushActiveNoteSaveAsync()
        _uiState.update { state ->
            if (state.noteBackStack.isNotEmpty()) {
                val prevId = state.noteBackStack.last()
                state.copy(
                    activeNoteId = prevId,
                    noteBackStack = state.noteBackStack.dropLast(1),
                    hasUnsavedChanges = false,
                    aiLatestReply = null,
                    aiErrorMessage = null,
                    screenTransitionIndex = state.screenTransitionIndex + 1
                )
            } else {
                state.copy(
                    activeNoteId = null,
                    hasUnsavedChanges = false,
                    aiLatestReply = null,
                    aiErrorMessage = null,
                    screenTransitionIndex = state.screenTransitionIndex + 1
                )
            }
        }
    }

    /** Soft delete: moves note into Trash Bin and cancels pending system alarms. */
    fun deleteNote(noteId: String) {
        requestMoveNoteToTrash(noteId)
    }

    private fun moveNoteToTrashInternal(noteId: String) {
        pendingSaveJobs.remove(noteId)?.cancel()
        ReminderScheduler.cancel(getApplication(), noteId)
        val now = System.currentTimeMillis()
        var trashed: CapsuleNote? = null
        _uiState.update { state ->
            val mapped = state.notes.map { n ->
                if (n.id == noteId) {
                    val next = n.copy(trashedAtMillis = now, pinned = false)
                    trashed = next
                    next
                } else n
            }
            state.copy(
                notes = sortNotes(mapped),
                activeNoteId = if (state.activeNoteId == noteId) null else state.activeNoteId,
                noteBackStack = state.noteBackStack.filterNot { it == noteId },
                hasUnsavedChanges = false,
                screenTransitionIndex = state.screenTransitionIndex + 1,
                toastMessage = "🗑️ 已移入回收站（可在首页或神龙工坊随时恢复）"
            )
        }
        trashed?.let { toSave ->
            viewModelScope.launch { repository.saveNote(toSave) }
        }
    }

    fun restoreNoteFromTrash(noteId: String) {
        var restored: CapsuleNote? = null
        _uiState.update { state ->
            val mapped = state.notes.map { n ->
                if (n.id == noteId) {
                    val next = n.copy(trashedAtMillis = null, updatedAt = System.currentTimeMillis())
                    restored = next
                    next
                } else n
            }
            state.copy(
                notes = sortNotes(mapped),
                toastMessage = "♻️ 已从回收站恢复胶囊笔记！"
            )
        }
        restored?.let { note ->
            val rem = note.reminderAtMillis
            if (rem != null && rem > System.currentTimeMillis()) {
                ReminderScheduler.schedule(getApplication(), note.id, note.title, rem)
            }
            viewModelScope.launch { repository.saveNote(note) }
        }
    }

    fun permanentlyDeleteNote(noteId: String) {
        pendingSaveJobs.remove(noteId)?.cancel()
        ReminderScheduler.cancel(getApplication(), noteId)
        _uiState.update { state ->
            state.copy(
                notes = state.notes.filterNot { it.id == noteId },
                activeNoteId = if (state.activeNoteId == noteId) null else state.activeNoteId,
                noteBackStack = state.noteBackStack.filterNot { it == noteId },
                toastMessage = "胶囊笔记已彻底销毁"
            )
        }
        viewModelScope.launch {
            repository.deleteNote(noteId)
            refreshStorageMetrics()
        }
    }

    fun emptyTrash() {
        val ids = _uiState.value.trashedNotes.map { it.id }
        if (ids.isEmpty()) return
        ids.forEach { id ->
            pendingSaveJobs.remove(id)?.cancel()
            ReminderScheduler.cancel(getApplication(), id)
        }
        val idSet = ids.toSet()
        _uiState.update { state ->
            state.copy(
                notes = state.notes.filterNot { it.id in idSet },
                toastMessage = "已清空回收站（共彻底销毁 ${ids.size} 篇）"
            )
        }
        viewModelScope.launch {
            ids.forEach { repository.deleteNote(it) }
            refreshStorageMetrics()
        }
    }

    fun togglePin(noteId: String) {
        updateNoteById(noteId) { it.copy(pinned = !it.pinned) }
    }

    fun updateNoteStarCount(noteId: String, stars: Int) {
        val clamped = stars.coerceIn(1, 7)
        updateNoteById(noteId) { it.copy(starCount = clamped) }
        if (clamped == 7) {
            _uiState.update {
                it.copy(
                    screenTransitionIndex = 1,
                    toastMessage = "🐉 已升级为七星球·神龙必达！召唤神龙降临！"
                )
            }
        }
    }

    fun updateActiveTitle(title: String) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteById(id) { it.copy(title = title) }
    }

    fun updateActiveStarCount(stars: Int) {
        val id = _uiState.value.activeNoteId ?: return
        updateNoteStarCount(id, stars)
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
        val note = _uiState.value.activeNote ?: return
        val removedBlock = note.blocks.firstOrNull { it.id == blockId }
        val orphanPath = removedBlock?.localCachedPath.orEmpty()
        val stillReferenced = orphanPath.isNotBlank() &&
            note.blocks.any { it.id != blockId && it.localCachedPath == orphanPath }

        updateNoteById(note.id, immediateSave = true) { current ->
            val remaining = current.blocks.filterNot { it.id == blockId }
            current.copy(blocks = remaining.ifEmpty { listOf(NoteBlock(type = BlockType.TEXT)) })
        }
        if (orphanPath.isNotBlank() && !stillReferenced) {
            viewModelScope.launch { repository.deleteOrphanCachedFile(orphanPath) }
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

    fun exportNoteAsMarkdown(noteId: String) {
        val note = _uiState.value.notes.firstOrNull { it.id == noteId } ?: return
        repository.shareMarkdownExport(note).onFailure { err ->
            _uiState.update { it.copy(toastMessage = "导出失败：${err.localizedMessage ?: ""}") }
        }
    }

    fun exportActiveNoteAsMarkdown() {
        val id = _uiState.value.activeNoteId ?: return
        exportNoteAsMarkdown(id)
    }

    suspend fun loadTextFileFullPreview(source: String): String {
        return repository.readTextPreview(source, maxChars = 16000)
    }

    fun openExternal(block: NoteBlock) {
        repository.openExternal(block).onFailure { err ->
            _uiState.update { it.copy(toastMessage = "未找到可打开该文件的应用：${err.localizedMessage ?: ""}") }
        }
    }

    private fun flushActiveNoteSaveAsync() {
        val note = _uiState.value.activeNote ?: return
        pendingSaveJobs.remove(note.id)?.cancel()
        viewModelScope.launch { repository.saveNote(note) }
    }

    private suspend fun flushAllPendingSaves() {
        val ids = pendingSaveJobs.keys.toList()
        ids.forEach { id ->
            pendingSaveJobs.remove(id)?.cancel()
            _uiState.value.notes.firstOrNull { it.id == id }?.let { repository.saveNote(it) }
        }
    }

    private fun updateNoteById(
        noteId: String,
        immediateSave: Boolean = false,
        transform: (CapsuleNote) -> CapsuleNote
    ) {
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
            state.copy(
                notes = sortNotes(mapped),
                hasUnsavedChanges = if (state.activeNoteId == noteId) true else state.hasUnsavedChanges
            )
        }
        updatedNote?.let { toSave ->
            pendingSaveJobs.remove(noteId)?.cancel()
            if (immediateSave) {
                viewModelScope.launch { repository.saveNote(toSave) }
            } else {
                pendingSaveJobs[noteId] = viewModelScope.launch {
                    delay(450L)
                    val latest = _uiState.value.notes.firstOrNull { it.id == noteId } ?: toSave
                    repository.saveNote(latest)
                    pendingSaveJobs.remove(noteId)
                }
            }
        }
    }

    private fun sortNotes(list: List<CapsuleNote>): List<CapsuleNote> =
        list.sortedWith(compareByDescending<CapsuleNote> { it.pinned }.thenByDescending { it.updatedAt })
}
