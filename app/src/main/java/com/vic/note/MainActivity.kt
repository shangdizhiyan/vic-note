package com.vic.note

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vic.note.ui.VicNoteViewModel
import com.vic.note.ui.screens.HomeScreen
import com.vic.note.ui.screens.NoteEditorScreen
import com.vic.note.ui.theme.VicNoteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: VicNoteViewModel = viewModel()
            val state by vm.uiState.collectAsState()

            LaunchedEffect(state.toastMessage) {
                state.toastMessage?.let { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    vm.consumeToast()
                }
            }

            VicNoteTheme(darkTheme = state.darkTheme) {
                val activeNote = state.activeNote
                if (activeNote == null) {
                    HomeScreen(
                        state = state,
                        onSearchChange = vm::setSearchQuery,
                        onStarFilterChange = vm::setStarFilter,
                        onToggleDarkTheme = vm::toggleDarkTheme,
                        onCreateNote = vm::createNewNote,
                        onOpenNote = vm::openNote,
                        onTogglePin = vm::togglePin,
                        onDeleteNote = vm::deleteNote
                    )
                } else {
                    BackHandler { vm.closeEditor() }
                    NoteEditorScreen(
                        note = activeNote,
                        busyMessage = state.busyMessage,
                        onBack = vm::closeEditor,
                        onTitleChange = vm::updateActiveTitle,
                        onStarCountChange = vm::updateActiveStarCount,
                        onTogglePin = { vm.togglePin(activeNote.id) },
                        onDeleteNote = { vm.deleteNote(activeNote.id) },
                        onAddTag = vm::addTagToActive,
                        onRemoveTag = vm::removeTagFromActive,
                        onAddTextBlock = vm::addTextBlock,
                        onUpdateBlockText = vm::updateBlockText,
                        onMoveBlock = vm::moveBlock,
                        onDeleteBlock = vm::deleteBlock,
                        onPickLocalUri = vm::addLocalUri,
                        onAddWebUrl = vm::addWebUrl,
                        onCacheBlock = vm::cacheBlockIntoCapsule,
                        onOpenExternal = vm::openExternal,
                        onLoadTextPreview = vm::loadTextFileFullPreview
                    )
                }
            }
        }
    }
}
