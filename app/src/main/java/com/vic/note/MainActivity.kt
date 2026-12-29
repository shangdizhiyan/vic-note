package com.vic.note

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.ImageLoader
import coil.memory.MemoryCache
import com.vic.note.data.ReminderScheduler
import com.vic.note.ui.MainTab
import com.vic.note.ui.PinPromptPurpose
import com.vic.note.ui.VicNoteViewModel
import com.vic.note.ui.components.AiAssistantSheet
import com.vic.note.ui.components.BackdropStudioDialog
import com.vic.note.ui.components.CapsuleLauncherSheet
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.DragonCharacterBackdrop
import com.vic.note.ui.components.ExportCenterDialog
import com.vic.note.ui.components.PinDialogMode
import com.vic.note.ui.components.PinLockDialog
import com.vic.note.ui.components.TrashBinDialog
import com.vic.note.ui.screens.HomeScreen
import com.vic.note.ui.screens.NoteEditorScreen
import com.vic.note.ui.screens.RadarScreen
import com.vic.note.ui.screens.ShenronWorkshopScreen
import com.vic.note.ui.screens.TrainingScreen
import com.vic.note.ui.theme.LocalDragonPalette
import com.vic.note.ui.theme.VicNoteTheme

class MainActivity : ComponentActivity() {

    private val vm: VicNoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val state by vm.uiState.collectAsState()

            LaunchedEffect(state.darkTheme) {
                if (state.darkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                }
            }
            var showBackdropStudio by remember { mutableStateOf(false) }
            var showCapsuleLauncher by remember { mutableStateOf(false) }
            var showTrashBin by remember { mutableStateOf(false) }
            var showAiAssistant by remember { mutableStateOf(false) }

            val notifPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            fun scheduleReminderWithPermission(triggerMillis: Long) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                vm.setActiveReminder(triggerMillis)
            }

            LaunchedEffect(state.storageSettings.memoryProfile) {
                val maxBytes = state.storageSettings.memoryProfile.imageCacheMb * 1024 * 1024
                val loader = ImageLoader.Builder(applicationContext)
                    .memoryCache {
                        MemoryCache.Builder(applicationContext)
                            .maxSizeBytes(maxBytes)
                            .build()
                    }
                    .build()
                Coil.setImageLoader(loader)
            }

            LaunchedEffect(state.toastMessage) {
                state.toastMessage?.let { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    vm.consumeToast()
                }
            }

            VicNoteTheme(darkTheme = state.darkTheme) {
                val palette = LocalDragonPalette.current

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.paperBackground)
                ) {
                    // Ambient Fine-Paper Dragon Ball Wallpaper Layer
                    if (state.backdropConfig.enabled) {
                        DragonCharacterBackdrop(
                            fighter = state.activeFighter,
                            customImagePath = state.activeCustomWallpaperPath,
                            opacity = state.backdropConfig.opacity
                        )
                    }

                    AnimatedContent(
                        targetState = state.activeNote != null,
                        transitionSpec = {
                            if (targetState) {
                                (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 18 }) togetherWith fadeOut(tween(150))
                            } else {
                                fadeIn(tween(200)) togetherWith fadeOut(tween(160))
                            }
                        },
                        label = "editor_home_transition"
                    ) { isEditorOpen ->
                        val activeNote = state.activeNote
                        if (isEditorOpen && activeNote != null) {
                            BackHandler { vm.navigateBackFromEditor() }
                            NoteEditorScreen(
                                note = activeNote,
                                categories = state.easyPrefs.categories,
                                activeFighterName = state.activeFighter.displayName,
                                hasUnsavedChanges = state.hasUnsavedChanges,
                                outgoingLinks = state.activeOutgoingLinks,
                                backlinks = state.activeBacklinks,
                                busyMessage = state.busyMessage,
                                onBack = vm::navigateBackFromEditor,
                                onSaveExplicitly = vm::saveActiveNoteExplicitly,
                                onTitleChange = vm::updateActiveTitle,
                                onStarCountChange = vm::updateActiveStarCount,
                                onCategoryChange = vm::updateActiveCategory,
                                onPaperColorChange = vm::updateActivePaperColor,
                                onSetReminder = ::scheduleReminderWithPermission,
                                onClearReminder = vm::clearActiveReminder,
                                onRequestToggleLock = { vm.requestToggleLockForNote(activeNote.id) },
                                onOpenBackdropStudio = { showBackdropStudio = true },
                                onTogglePin = { vm.togglePin(activeNote.id) },
                                onDuplicateNote = vm::duplicateActiveNote,
                                onOpenExportCenter = { vm.requestExportNote(activeNote.id) },
                                onOpenAiAssistant = { showAiAssistant = true },
                                onGeneratePanoramicMindMap = vm::generatePanoramicMindMapForActiveNote,
                                onDeleteNote = { vm.requestMoveNoteToTrash(activeNote.id) },
                                onAddTag = vm::addTagToActive,
                                onRemoveTag = vm::removeTagFromActive,
                                onAddTextBlock = vm::addTextBlock,
                                onAddChecklistBlock = vm::addChecklistBlock,
                                onAddToggleBlock = vm::addToggleBlock,
                                onAddCalloutBlock = vm::addCalloutBlock,
                                onAddCodeBlock = vm::addCodeBlock,
                                onAddMindMapBlock = vm::addMindMapBlock,
                                onAddDrawingBlock = vm::addDrawingBlock,
                                onUpdateBlockText = vm::updateBlockText,
                                onUpdateBlockDisplayName = vm::updateBlockDisplayName,
                                onUpdateMindMapRoot = vm::updateMindMapRoot,
                                onUpdateDrawingStrokes = vm::updateDrawingStrokes,
                                onAddChecklistItem = vm::addChecklistItem,
                                onToggleChecklistItem = vm::toggleChecklistItem,
                                onUpdateChecklistItemText = vm::updateChecklistItemText,
                                onDeleteChecklistItem = vm::deleteChecklistItem,
                                onMoveBlock = vm::moveBlock,
                                onDeleteBlock = vm::deleteBlock,
                                onPickLocalUri = vm::addLocalUri,
                                onAddWebUrl = vm::addWebUrl,
                                onCacheBlock = vm::cacheBlockIntoCapsule,
                                onOpenExternal = vm::openExternal,
                                onOpenOrCreateWikiLink = vm::openOrCreateNoteByTitle,
                                onOpenBacklinkNote = { id -> vm.openNote(id, pushCurrentToStack = true) },
                                onLoadTextPreview = vm::loadTextFileFullPreview
                            )
                        } else {
                            BackHandler(enabled = state.selectedTab != MainTab.CAPSULES) {
                                vm.selectTab(MainTab.CAPSULES)
                            }

                            Scaffold(
                                containerColor = Color.Transparent,
                                floatingActionButton = {
                                    if (state.selectedTab != MainTab.SHENRON) {
                                        DragonBallLauncherFab(
                                            onClick = { showCapsuleLauncher = true }
                                        )
                                    }
                                },
                                bottomBar = {
                                    DragonBottomNavBar(
                                        selectedTab = state.selectedTab,
                                        onSelectTab = vm::selectTab
                                    )
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = innerPadding.calculateBottomPadding())
                                ) {
                                    AnimatedContent(
                                        targetState = state.selectedTab,
                                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                        label = "main_tab_crossfade"
                                    ) { tab ->
                                        when (tab) {
                                            MainTab.CAPSULES -> HomeScreen(
                                                state = state,
                                                onJumpToRadarSearch = vm::jumpToRadarSearch,
                                                onToggleMasonryGrid = vm::toggleMasonryGrid,
                                                onOpenTrashBin = { showTrashBin = true },
                                                onSelectSortMode = vm::setSortMode,
                                                onSelectCategory = vm::selectCategory,
                                                onAddCategory = vm::addCustomCategory,
                                                onDeleteCategory = vm::deleteCustomCategory,
                                                onCycleCharacterNow = vm::cycleCharacterNow,
                                                onOpenNote = { vm.openNote(it) },
                                                onTogglePin = vm::togglePin,
                                                onRequestToggleLock = vm::requestToggleLockForNote,
                                                onChangeNoteStar = vm::updateNoteStarCount,
                                                onExportNote = { id -> vm.requestExportNote(id) },
                                                onDeleteNote = vm::requestMoveNoteToTrash
                                            )

                                            MainTab.RADAR -> RadarScreen(
                                                state = state,
                                                onSearchChange = vm::setSearchQuery,
                                                onSelectStar = vm::setRadarStarFilter,
                                                onSelectTag = vm::setRadarTagFilter,
                                                onSelectMediaCategory = vm::setRadarMediaFilter,
                                                onClearAllFilters = vm::clearAllRadarFilters,
                                                onOpenNote = { vm.openNote(it) },
                                                onOpenExternalBlock = vm::openExternal
                                            )

                                            MainTab.TRAINING -> TrainingScreen(
                                                state = state,
                                                onOpenTodayDaily = vm::openOrCreateTodayDailyNote,
                                                onOpenNote = { vm.openNote(it) },
                                                onRerollRandom = vm::rerollRandomReview,
                                                onCreateFromTemplate = vm::createNoteFromTemplate
                                            )

                                            MainTab.SHENRON -> ShenronWorkshopScreen(
                                                state = state,
                                                onToggleDarkTheme = vm::toggleDarkTheme,
                                                onToggleBackdropEnabled = vm::setBackdropEnabled,
                                                onToggleAutoRotate = vm::setBackdropAutoRotate,
                                                onSelectLockedFighter = vm::selectLockedFighter,
                                                onOpacityChange = vm::setBackdropOpacity,
                                                onCycleCharacterNow = vm::cycleCharacterNow,
                                                onImportWallpapers = vm::importCustomWallpapers,
                                                onRemoveCustomWallpaper = vm::removeCustomWallpaper,
                                                onSelectStorageLimit = vm::setStorageLimitTier,
                                                onSelectMemoryProfile = vm::setMemoryProfile,
                                                onClearTempCache = vm::clearTemporaryCache,
                                                suggestedBackupFileName = vm::suggestedVaultBackupFileName,
                                                onExportFullVault = vm::exportFullVaultBackup,
                                                onRestoreFullVault = vm::restoreFullVaultBackup,
                                                onOpenTrashBin = { showTrashBin = true },
                                                onRequestChangePin = vm::requestChangePin,
                                                onSaveDeepSeekConfig = vm::saveDeepSeekConfig,
                                                onTestDeepSeekConnection = vm::testDeepSeekConnection
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showCapsuleLauncher) {
                        CapsuleLauncherSheet(
                            onDismiss = { showCapsuleLauncher = false },
                            onQuickCapture = vm::quickCapture,
                            onCreateTemplate = vm::createNoteFromTemplate,
                            onOpenTodayDaily = vm::openOrCreateTodayDailyNote,
                            onCreateWithLocalUri = vm::createNoteWithLocalUri
                        )
                    }

                    state.pendingExportNoteId?.let { targetId ->
                        val targetNote = state.notes.firstOrNull { it.id == targetId }
                        if (targetNote != null) {
                            ExportCenterDialog(
                                note = targetNote,
                                suggestedFileName = { fmt -> vm.suggestedExportFileName(targetNote, fmt) },
                                onExportShare = { fmt -> vm.exportNoteShare(targetNote.id, fmt) },
                                onExportSaveToUri = { fmt, uri ->
                                    vm.consumePendingExport()
                                    vm.exportNoteToUri(targetNote.id, fmt, uri)
                                },
                                onDismiss = vm::consumePendingExport
                            )
                        }
                    }

                    if (showTrashBin) {
                        TrashBinDialog(
                            trashedNotes = state.trashedNotes,
                            onRestore = vm::restoreNoteFromTrash,
                            onDeletePermanently = vm::permanentlyDeleteNote,
                            onEmptyTrash = vm::emptyTrash,
                            onDismiss = { showTrashBin = false }
                        )
                    }

                    if (showAiAssistant && state.activeNote != null) {
                        AiAssistantSheet(
                            config = state.deepSeekConfig,
                            noteImageCount = state.activeNoteVisualCount,
                            includeImages = state.aiIncludeImages,
                            isLoading = state.aiLoading,
                            latestReply = state.aiLatestReply,
                            errorMessage = state.aiErrorMessage,
                            onToggleIncludeImages = vm::setAiIncludeImages,
                            onSaveConfig = vm::saveDeepSeekConfig,
                            onTestConnection = vm::testDeepSeekConnection,
                            onRunPrompt = vm::runDeepSeekOnActiveNote,
                            onInsertAsText = vm::insertAiTextAsBlock,
                            onInsertAsCallout = vm::insertAiTextAsCallout,
                            onInsertAsMindMap = vm::insertAiTextAsMindMap,
                            onInsertAsChecklist = vm::insertAiTextAsChecklist,
                            onDismiss = { showAiAssistant = false }
                        )
                    }

                    state.pinPrompt?.let { prompt ->
                        val isFirstSetup = state.easyPrefs.pinHash.isNullOrBlank()
                        val dialogMode = when {
                            isFirstSetup || prompt.purpose == PinPromptPurpose.CHANGE_PIN_SET_NEW -> PinDialogMode.SETUP_NEW
                            prompt.purpose == PinPromptPurpose.CHANGE_PIN_VERIFY_OLD -> PinDialogMode.CHANGE_PIN
                            else -> PinDialogMode.VERIFY_EXISTING
                        }
                        val subtitle = when {
                            isFirstSetup -> "首次使用密码锁，请设置 4 位数字密码（本机 SHA-256 安全加密）"
                            prompt.purpose == PinPromptPurpose.CHANGE_PIN_VERIFY_OLD -> "请先验证当前 4 位密码，验证通过后即可重设新密码"
                            prompt.purpose == PinPromptPurpose.CHANGE_PIN_SET_NEW -> "请输入新的 4 位胶囊密码并再次确认"
                            prompt.purpose == PinPromptPurpose.UNLOCK_TO_OPEN -> "输入 4 位胶囊密码以打开加密笔记"
                            prompt.purpose == PinPromptPurpose.UNLOCK_TO_EXPORT -> "验证 4 位密码以导出此加密笔记"
                            prompt.purpose == PinPromptPurpose.UNLOCK_TO_TRASH -> "验证 4 位密码以将此加密笔记移入回收站"
                            prompt.purpose == PinPromptPurpose.DISABLE_LOCK -> "验证 4 位密码以解除此笔记的加密锁"
                            else -> "验证 4 位密码以加密此笔记"
                        }
                        PinLockDialog(
                            mode = dialogMode,
                            subtitle = subtitle,
                            errorText = prompt.error,
                            onSubmitPin = vm::submitPin,
                            onDismiss = vm::dismissPinPrompt
                        )
                    }

                    if (showBackdropStudio) {
                        BackdropStudioDialog(
                            config = state.backdropConfig,
                            activeFighter = state.activeFighter,
                            onDismiss = { showBackdropStudio = false },
                            onToggleEnabled = vm::setBackdropEnabled,
                            onToggleAutoRotate = vm::setBackdropAutoRotate,
                            onSelectLockedFighter = vm::selectLockedFighter,
                            onOpacityChange = vm::setBackdropOpacity,
                            onCycleNow = vm::cycleCharacterNow,
                            onImportWallpapers = vm::importCustomWallpapers,
                            onRemoveCustomWallpaper = vm::removeCustomWallpaper
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val reminderNoteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID)
        if (!reminderNoteId.isNullOrBlank()) {
            vm.openNote(reminderNoteId)
            return
        }
        val action = intent.action ?: return
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)

        when (action) {
            Intent.ACTION_SEND -> {
                val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri != null) {
                    vm.handleSharedUris(listOf(streamUri), subject)
                } else {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!text.isNullOrBlank()) {
                        vm.handleSharedText(text, subject)
                    }
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val uris: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                if (!uris.isNullOrEmpty()) {
                    vm.handleSharedUris(uris, subject)
                }
            }
        }
    }
}

@Composable
private fun DragonBallLauncherFab(onClick: () -> Unit) {
    val palette = LocalDragonPalette.current
    Surface(
        shape = CircleShape,
        color = palette.gokuOrange,
        shadowElevation = 6.dp,
        modifier = Modifier
            .size(54.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "打开万能胶囊发射台",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun DragonBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val palette = LocalDragonPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Surface(
            color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.92f else 0.94f),
            border = BorderStroke(0.7.dp, palette.inkBorder),
            shape = RoundedCornerShape(28.dp),
            shadowElevation = if (palette.isDark) 4.dp else 6.dp
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                NavTabButton(
                    icon = if (selectedTab == MainTab.CAPSULES) Icons.Default.FolderSpecial else Icons.Outlined.FolderSpecial,
                    label = MainTab.CAPSULES.label,
                    selected = selectedTab == MainTab.CAPSULES,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(MainTab.CAPSULES) }
                )
                NavTabButton(
                    icon = if (selectedTab == MainTab.RADAR) Icons.Default.Radar else Icons.Outlined.Radar,
                    label = MainTab.RADAR.label,
                    selected = selectedTab == MainTab.RADAR,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(MainTab.RADAR) }
                )
                NavTabButton(
                    icon = if (selectedTab == MainTab.TRAINING) Icons.Default.Bolt else Icons.Outlined.Bolt,
                    label = MainTab.TRAINING.label,
                    selected = selectedTab == MainTab.TRAINING,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(MainTab.TRAINING) }
                )
                NavTabButton(
                    icon = if (selectedTab == MainTab.SHENRON) Icons.Default.AutoAwesome else Icons.Outlined.AutoAwesome,
                    label = MainTab.SHENRON.label,
                    selected = selectedTab == MainTab.SHENRON,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(MainTab.SHENRON) }
                )
            }
        }
    }
}

@Composable
private fun NavTabButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalDragonPalette.current
    val activeBg = if (palette.isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    val activeTint = palette.gokuOrange
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) activeBg else Color.Transparent,
        modifier = modifier
            .padding(horizontal = 3.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeTint else palette.mutedText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) activeTint else palette.mutedText
            )
        }
    }
}
