package com.vic.note

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.vic.note.ui.VicNoteViewModel
import com.vic.note.ui.components.BackdropStudioDialog
import com.vic.note.ui.components.DragonCharacterBackdrop
import com.vic.note.ui.screens.HomeScreen
import com.vic.note.ui.screens.NoteEditorScreen
import com.vic.note.ui.theme.VicNoteTheme

class MainActivity : ComponentActivity() {

    private val vm: VicNoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val state by vm.uiState.collectAsState()
            var showBackdropStudio by remember { mutableStateOf(false) }

            LaunchedEffect(state.toastMessage) {
                state.toastMessage?.let { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    vm.consumeToast()
                }
            }

            VicNoteTheme(darkTheme = state.darkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Dynamic Dragon Ball Character Background Layer (rotates on every screen transition)
                    if (state.backdropConfig.enabled) {
                        DragonCharacterBackdrop(
                            fighter = state.activeFighter,
                            customImagePath = state.activeCustomWallpaperPath,
                            opacity = state.backdropConfig.opacity
                        )
                    }

                    val activeNote = state.activeNote
                    if (activeNote == null) {
                        HomeScreen(
                            state = state,
                            onSearchChange = vm::setSearchQuery,
                            onStarFilterChange = vm::setStarFilter,
                            onToggleSortMode = vm::toggleSortMode,
                            onToggleDarkTheme = vm::toggleDarkTheme,
                            onOpenBackdropStudio = { showBackdropStudio = true },
                            onCycleCharacterNow = vm::cycleCharacterNow,
                            onQuickCapture = vm::quickCapture,
                            onOpenTodayDaily = vm::openOrCreateTodayDailyNote,
                            onOpenRandomReview = vm::openRandomReviewNote,
                            onCreateFromTemplate = vm::createNoteFromTemplate,
                            onOpenNote = vm::openNote,
                            onTogglePin = vm::togglePin,
                            onDeleteNote = vm::deleteNote
                        )
                    } else {
                        BackHandler { vm.closeEditor() }
                        NoteEditorScreen(
                            note = activeNote,
                            activeFighterName = state.activeFighter.displayName,
                            outgoingLinks = state.activeOutgoingLinks,
                            backlinks = state.activeBacklinks,
                            busyMessage = state.busyMessage,
                            onBack = vm::closeEditor,
                            onTitleChange = vm::updateActiveTitle,
                            onStarCountChange = vm::updateActiveStarCount,
                            onOpenBackdropStudio = { showBackdropStudio = true },
                            onTogglePin = { vm.togglePin(activeNote.id) },
                            onExportMarkdown = vm::exportActiveNoteAsMarkdown,
                            onDeleteNote = { vm.deleteNote(activeNote.id) },
                            onAddTag = vm::addTagToActive,
                            onRemoveTag = vm::removeTagFromActive,
                            onAddTextBlock = vm::addTextBlock,
                            onAddChecklistBlock = vm::addChecklistBlock,
                            onAddToggleBlock = vm::addToggleBlock,
                            onAddCalloutBlock = vm::addCalloutBlock,
                            onAddCodeBlock = vm::addCodeBlock,
                            onUpdateBlockText = vm::updateBlockText,
                            onUpdateBlockDisplayName = vm::updateBlockDisplayName,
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
                            onOpenBacklinkNote = vm::openNote,
                            onLoadTextPreview = vm::loadTextFileFullPreview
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
