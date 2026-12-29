package com.vic.note.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vic.note.data.KnowledgeGraphEngine
import com.vic.note.data.MediaClassifier
import com.vic.note.data.MindMapEngine
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.DragonImportanceLevel
import com.vic.note.model.DrawingStroke
import com.vic.note.model.MindMapNode
import com.vic.note.model.NoteBlock
import com.vic.note.model.NotePaperColor
import com.vic.note.ui.components.CapsulePill
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.DrawingBlockCardBody
import com.vic.note.ui.components.FullscreenImageDialog
import com.vic.note.ui.components.InlineAudioPlayer
import com.vic.note.ui.components.InlineVideoPlayer
import com.vic.note.ui.components.MangaCard
import com.vic.note.ui.components.MindMapBlockCardBody
import com.vic.note.ui.components.ReminderPickerDialog
import com.vic.note.ui.components.toMediaUri
import com.vic.note.ui.theme.LocalDragonPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    note: CapsuleNote,
    categories: List<String>,
    activeFighterName: String,
    hasUnsavedChanges: Boolean,
    outgoingLinks: List<String>,
    backlinks: List<CapsuleNote>,
    busyMessage: String?,
    onBack: () -> Unit,
    onSaveExplicitly: () -> Unit,
    onTitleChange: (String) -> Unit,
    onStarCountChange: (Int) -> Unit,
    onCategoryChange: (String) -> Unit,
    onPaperColorChange: (String) -> Unit,
    onSetReminder: (Long) -> Unit,
    onClearReminder: () -> Unit,
    onRequestToggleLock: () -> Unit,
    onOpenBackdropStudio: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicateNote: () -> Unit,
    onOpenExportCenter: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onGeneratePanoramicMindMap: () -> Unit,
    onDeleteNote: () -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onAddTextBlock: () -> Unit,
    onAddChecklistBlock: () -> Unit,
    onAddToggleBlock: () -> Unit,
    onAddCalloutBlock: () -> Unit,
    onAddCodeBlock: () -> Unit,
    onAddMindMapBlock: () -> Unit,
    onAddDrawingBlock: () -> Unit,
    onUpdateBlockText: (String, String) -> Unit,
    onUpdateBlockDisplayName: (String, String) -> Unit,
    onUpdateMindMapRoot: (String, MindMapNode) -> Unit,
    onUpdateDrawingStrokes: (String, List<DrawingStroke>) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onUpdateChecklistItemText: (String, String, String) -> Unit,
    onDeleteChecklistItem: (String, String) -> Unit,
    onMoveBlock: (String, Int) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onPickLocalUri: (Uri) -> Unit,
    onAddWebUrl: (String) -> Unit,
    onCacheBlock: (String) -> Unit,
    onOpenExternal: (NoteBlock) -> Unit,
    onOpenOrCreateWikiLink: (String) -> Unit,
    onOpenBacklinkNote: (String) -> Unit,
    onLoadTextPreview: suspend (String) -> String
) {
    val palette = LocalDragonPalette.current
    val currentLevel = remember(note.starCount) { DragonImportanceLevel.fromStars(note.starCount) }
    val paperColor = remember(note.paperColorId) { NotePaperColor.fromId(note.paperColorId) }

    var showStarPicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showPaperPicker by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showWebDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingDeleteBlock by remember { mutableStateOf<NoteBlock?>(null) }
    var previewImageBlock by remember { mutableStateOf<NoteBlock?>(null) }
    val charCount = remember(note.title, note.blocks) { KnowledgeGraphEngine.countNoteCharacters(note) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickLocalUri(uri)
    }

    Scaffold(
        containerColor = paperColor.cardColor(palette.isDark).copy(alpha = if (palette.isDark) 0.76f else 0.82f),
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = paperColor.cardColor(palette.isDark).copy(alpha = if (palette.isDark) 0.94f else 0.96f),
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    title = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.paperBackground.copy(alpha = if (palette.isDark) 0.55f else 0.85f),
                            border = BorderStroke(0.7.dp, palette.inkBorder),
                            modifier = Modifier.clickable { showStarPicker = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                DragonBallBadge(stars = note.starCount, size = 18.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${currentLevel.ballName} · ${currentLevel.rankTitle}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        // DeepSeek AI Assistant Trigger
                        IconButton(onClick = onOpenAiAssistant) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "DeepSeek AI 助手",
                                tint = palette.gokuOrange,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        // Refined minimalist Save Status Pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasUnsavedChanges) palette.gokuOrange else palette.radarGreen.copy(alpha = 0.14f),
                            border = if (hasUnsavedChanges) null else BorderStroke(0.7.dp, palette.radarGreen.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clickable(onClick = onSaveExplicitly)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasUnsavedChanges) Icons.Default.Save else Icons.Default.Check,
                                    contentDescription = "保存笔记",
                                    tint = if (hasUnsavedChanges) Color.White else palette.radarGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (hasUnsavedChanges) "保存" else "已保存",
                                    color = if (hasUnsavedChanges) Color.White else palette.radarGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "更多操作")
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("导出 PDF / MD / HTML / TXT / ZIP", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.IosShare, contentDescription = null, tint = palette.gokuOrange) },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenExportCenter()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("一键生成整篇思维导图", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null, tint = palette.capsuleCyan) },
                                    onClick = {
                                        showMoreMenu = false
                                        onGeneratePanoramicMindMap()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (note.pinned) "取消置顶" else "置顶笔记", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null, tint = palette.radarGreen) },
                                    onClick = {
                                        showMoreMenu = false
                                        onTogglePin()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("设置定时提醒闹钟", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null, tint = palette.gokuOrange) },
                                    onClick = {
                                        showMoreMenu = false
                                        showReminderDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (note.locked) "解除隐私密码锁" else "给这篇笔记加密码锁", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = palette.starRed) },
                                    onClick = {
                                        showMoreMenu = false
                                        onRequestToggleLock()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("氛围壁纸与背景工坊", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.Wallpaper, contentDescription = null, tint = palette.dragonGold) },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenBackdropStudio()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("复制笔记副本", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = palette.kameBlue) },
                                    onClick = {
                                        showMoreMenu = false
                                        onDuplicateNote()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("移入回收站（可恢复）", color = palette.starRed, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = palette.starRed) },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.6.dp, color = palette.inkBorder)
            }
        },
        bottomBar = {
            Surface(
                color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.96f else 0.98f),
                border = BorderStroke(0.6.dp, palette.inkBorder),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.ime)
                    )
                ) {
                    if (busyMessage != null) {
                        LinearProgressIndicator(
                            color = palette.gokuOrange,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = busyMessage,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.gokuOrange,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        InsertActionChip(Icons.Default.TextFields, "文字", palette.kameBlue, onAddTextBlock)
                        InsertActionChip(Icons.Default.Brush, "手写涂鸦", palette.starRed, onAddDrawingBlock)
                        InsertActionChip(Icons.Default.AccountTree, "思维导图", palette.capsuleCyan, onAddMindMapBlock)
                        InsertActionChip(Icons.Default.CheckBox, "待办清单", palette.radarGreen, onAddChecklistBlock)
                        InsertActionChip(Icons.Default.ExpandMore, "折叠块", palette.dragonGold, onAddToggleBlock)
                        InsertActionChip(Icons.Default.Bolt, "高亮提示", palette.gokuOrange, onAddCalloutBlock)
                        InsertActionChip(Icons.Default.Code, "代码块", palette.kameBlue, onAddCodeBlock)
                        InsertActionChip(Icons.Default.Image, "图片", palette.gokuOrange) {
                            openDocumentLauncher.launch(arrayOf("image/*"))
                        }
                        InsertActionChip(Icons.Default.AudioFile, "音频", palette.radarGreen) {
                            openDocumentLauncher.launch(arrayOf("audio/*"))
                        }
                        InsertActionChip(Icons.Default.VideoFile, "视频", palette.starRed) {
                            openDocumentLauncher.launch(arrayOf("video/*"))
                        }
                        InsertActionChip(Icons.AutoMirrored.Filled.InsertDriveFile, "任意文件", palette.dragonGold) {
                            openDocumentLauncher.launch(arrayOf("*/*"))
                        }
                        InsertActionChip(Icons.Default.Link, "网络文件/链接", palette.capsuleCyan) {
                            showWebDialog = true
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Title, Easy Notes Category/Paper/Reminder Strip & Tags Header Card
            item(key = "header") {
                MangaCard(
                    containerColor = paperColor.cardColor(palette.isDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.kameBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.kameBlue.copy(alpha = 0.6f)),
                            modifier = Modifier.clickable { showCategoryPicker = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = palette.kameBlue, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(note.category, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = paperColor.swatchColor().copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, palette.inkBorder.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable { showPaperPicker = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = null, tint = palette.gokuOrange, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(paperColor.label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (note.reminderAtMillis != null) palette.gokuOrange.copy(alpha = 0.22f) else palette.paperBackground.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (note.reminderAtMillis != null) palette.gokuOrange else palette.inkBorder.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { showReminderDialog = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Alarm, contentDescription = null, tint = palette.gokuOrange, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (note.reminderAtMillis != null) "已设闹钟" else "加提醒",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.paperBackground.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, palette.inkBorder.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "$charCount 字 · ${note.blocks.size} 块",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.mutedText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = note.title,
                        onValueChange = onTitleChange,
                        placeholder = {
                            Text(
                                text = "输入胶囊标题...",
                                fontWeight = FontWeight.Black,
                                fontSize = 19.sp,
                                color = palette.mutedText
                            )
                        },
                        textStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.gokuOrange,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        note.tags.forEach { tag ->
                            CapsulePill(
                                label = "#$tag ×",
                                accentColor = palette.gokuOrange,
                                onClick = { onRemoveTag(tag) }
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.kameBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, palette.kameBlue.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable { showTagDialog = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = palette.kameBlue
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "加标签",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (palette.isDark) palette.dragonGold else palette.kameBlue
                                )
                            }
                        }
                    }

                    // Obsidian-style Outgoing [[WikiLinks]] quick jumper
                    if (outgoingLinks.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = palette.inkBorder.copy(alpha = 0.12f))
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Hub,
                                contentDescription = null,
                                tint = palette.capsuleCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "双链跳转（点击打开或自动新建）：",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.mutedText
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            outgoingLinks.forEach { linkTitle ->
                                CapsulePill(
                                    label = "[[$linkTitle]]",
                                    accentColor = palette.capsuleCyan,
                                    onClick = { onOpenOrCreateWikiLink(linkTitle) }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Content Blocks
            itemsIndexed(note.blocks, key = { _, block -> block.id }) { index, block ->
                BlockCardItem(
                    block = block,
                    canMoveUp = index > 0,
                    canMoveDown = index < note.blocks.lastIndex,
                    onTextChange = { onUpdateBlockText(block.id, it) },
                    onDisplayNameChange = { onUpdateBlockDisplayName(block.id, it) },
                    onUpdateMindMapRoot = { root -> onUpdateMindMapRoot(block.id, root) },
                    onUpdateDrawingStrokes = { strokes -> onUpdateDrawingStrokes(block.id, strokes) },
                    cardPaperColor = paperColor.cardColor(palette.isDark),
                    onAddChecklistItem = { onAddChecklistItem(block.id) },
                    onToggleChecklistItem = { itemId -> onToggleChecklistItem(block.id, itemId) },
                    onUpdateChecklistItemText = { itemId, txt -> onUpdateChecklistItemText(block.id, itemId, txt) },
                    onDeleteChecklistItem = { itemId -> onDeleteChecklistItem(block.id, itemId) },
                    onMoveUp = { onMoveBlock(block.id, -1) },
                    onMoveDown = { onMoveBlock(block.id, 1) },
                    onDelete = {
                        val hasContent = block.text.isNotBlank() ||
                            block.uri.isNotBlank() ||
                            block.localCachedPath.isNotBlank() ||
                            block.drawingStrokes.isNotEmpty() ||
                            block.mindMapRoot != null ||
                            block.checklistItems.any { it.text.isNotBlank() }
                        if (hasContent) {
                            pendingDeleteBlock = block
                        } else {
                            onDeleteBlock(block.id)
                        }
                    },
                    onCache = { onCacheBlock(block.id) },
                    onOpenExternal = { onOpenExternal(block) },
                    onPreviewImage = { previewImageBlock = block },
                    onLoadTextPreview = onLoadTextPreview
                )
            }

            // 3. Obsidian-style Backlinks Panel
            if (backlinks.isNotEmpty()) {
                item(key = "backlinks") {
                    MangaCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Hub,
                                contentDescription = null,
                                tint = palette.radarGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "反向链接 · ${backlinks.size} 颗胶囊引用了本笔记",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = palette.radarGreen
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            backlinks.forEach { refNote ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.radarGreen.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, palette.radarGreen.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenBacklinkNote(refNote.id) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        DragonBallBadge(stars = refNote.starCount, size = 20.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = refNote.title.ifBlank { "未命名胶囊" },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("跳转 →", fontSize = 11.sp, color = palette.radarGreen, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showCategoryPicker) {
        AlertDialog(
            onDismissRequest = { showCategoryPicker = false },
            title = { Text("选择笔记分类", fontWeight = FontWeight.Black) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = note.category == cat
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) palette.gokuOrange else palette.cardSurface,
                            border = BorderStroke(1.2.dp, if (selected) palette.inkBorder else palette.inkBorder.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable {
                                onCategoryChange(cat)
                                showCategoryPicker = false
                            }
                        ) {
                            Text(
                                text = cat,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCategoryPicker = false }) { Text("关闭") } }
        )
    }

    if (showPaperPicker) {
        AlertDialog(
            onDismissRequest = { showPaperPicker = false },
            title = { Text("选择彩色便签信纸", fontWeight = FontWeight.Black) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NotePaperColor.entries.forEach { pc ->
                        val selected = note.paperColorId == pc.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pc.cardColor(palette.isDark),
                            border = BorderStroke(
                                if (selected) 2.5.dp else 1.2.dp,
                                if (selected) palette.gokuOrange else palette.inkBorder.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.clickable {
                                onPaperColorChange(pc.id)
                                showPaperPicker = false
                            }
                        ) {
                            Text(
                                text = pc.label + if (selected) " ✓" else "",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPaperPicker = false }) { Text("关闭") } }
        )
    }

    if (showReminderDialog) {
        ReminderPickerDialog(
            currentReminderMillis = note.reminderAtMillis,
            onSetReminder = onSetReminder,
            onClearReminder = onClearReminder,
            onDismiss = { showReminderDialog = false }
        )
    }

    // 7-Tier Dragon Ball Importance Level Picker Dialog (7-Star -> 1-Star)
    if (showStarPicker) {
        AlertDialog(
            onDismissRequest = { showStarPicker = false },
            title = { Text("七龙珠重要性等级划分", fontWeight = FontWeight.Black) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    DragonImportanceLevel.entries.reversed().forEach { level ->
                        val selected = note.starCount == level.stars
                        val accent = level.accentColor()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else palette.cardSurface,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) accent else palette.inkBorder.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onStarCountChange(level.stars)
                                    showStarPicker = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                DragonBallBadge(stars = level.stars, size = 32.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${level.ballName} · ${level.rankTitle} (Lv.${level.stars})",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = level.description,
                                        fontSize = 11.sp,
                                        color = palette.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStarPicker = false }) { Text("关闭") }
            }
        )
    }

    if (showTagDialog) {
        var tagInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            title = { Text("添加胶囊标签", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    singleLine = true,
                    placeholder = { Text("例如：学习 / 灵感 / 项目") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddTag(tagInput)
                    showTagDialog = false
                }) {
                    Text("添加", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false }) { Text("取消") }
            }
        )
    }

    if (showWebDialog) {
        var urlInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWebDialog = false },
            title = { Text("装入网络文件或链接", fontWeight = FontWeight.Black) },
            text = {
                Column {
                    Text(
                        text = "支持任意网址、在线图片、在线音视频直链（MP3/MP4/M3U8）或远程文件链接，自动识别并支持离线下载。",
                        fontSize = 12.sp,
                        color = palette.mutedText
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        singleLine = true,
                        placeholder = { Text("https://...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = urlInput.trim()
                    if (trimmed.isNotEmpty()) onAddWebUrl(trimmed)
                    showWebDialog = false
                }) {
                    Text("嗅探并装入", color = palette.gokuOrange, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWebDialog = false }) { Text("取消") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("移入回收站？", fontWeight = FontWeight.Black) },
            text = { Text("这篇胶囊将移入回收站并取消定时提醒，随时可在回收站无损恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteNote()
                }) {
                    Text("移入回收站", color = palette.starRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    pendingDeleteBlock?.let { blk ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBlock = null },
            title = { Text("删除这个内容块？", fontWeight = FontWeight.Black) },
            text = { Text("该内容块包含已录入的内容或附件，删除后将同时清理其孤儿托管缓存。") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteBlock(blk.id)
                    pendingDeleteBlock = null
                }) {
                    Text("确认删除", color = palette.starRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBlock = null }) { Text("取消") }
            }
        )
    }

    previewImageBlock?.let { imgBlock ->
        FullscreenImageDialog(
            model = toMediaUri(imgBlock.effectiveSource()),
            title = imgBlock.displayName,
            onDismiss = { previewImageBlock = null }
        )
    }
}

@Composable
private fun InsertActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalDragonPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.paperBackground.copy(alpha = if (palette.isDark) 0.72f else 0.90f),
        border = BorderStroke(0.7.dp, palette.inkBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
            )
        }
    }
}

@Composable
private fun BlockCardItem(
    block: NoteBlock,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onTextChange: (String) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onUpdateMindMapRoot: (MindMapNode) -> Unit,
    onUpdateDrawingStrokes: (List<DrawingStroke>) -> Unit,
    cardPaperColor: Color,
    onAddChecklistItem: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onUpdateChecklistItemText: (String, String) -> Unit,
    onDeleteChecklistItem: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onCache: () -> Unit,
    onOpenExternal: () -> Unit,
    onPreviewImage: () -> Unit,
    onLoadTextPreview: suspend (String) -> String
) {
    val palette = LocalDragonPalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val (typeTitle, typeColor) = when (block.type) {
        BlockType.TEXT -> "文字块" to palette.kameBlue
        BlockType.CHECKLIST -> "待办清单" to palette.radarGreen
        BlockType.TOGGLE -> "折叠抽屉" to palette.dragonGold
        BlockType.CALLOUT -> "高亮提示" to palette.gokuOrange
        BlockType.CODE -> "代码块" to palette.kameBlue
        BlockType.MINDMAP -> "思维导图" to palette.capsuleCyan
        BlockType.DRAWING -> "手写涂鸦" to palette.starRed
        BlockType.LOCAL_TEXT_FILE -> "本地文本文件" to palette.kameBlue
        BlockType.IMAGE -> (if (block.isRemote) "网络图片" else "本地图片") to palette.gokuOrange
        BlockType.AUDIO -> (if (block.isRemote) "网络音频" else "本地音频") to palette.radarGreen
        BlockType.VIDEO -> (if (block.isRemote) "网络视频" else "本地视频") to palette.starRed
        BlockType.LOCAL_FILE -> "本地文件附件" to palette.dragonGold
        BlockType.WEB_RESOURCE -> "网络文件 / 链接" to palette.capsuleCyan
    }

    // Distraction-free fine-paper writing canvas for plain TEXT blocks
    if (block.type == BlockType.TEXT) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardPaperColor,
            border = BorderStroke(0.6.dp, palette.inkBorder.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                if (canMoveUp || canMoveDown) {
                    Row(
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (canMoveUp) {
                            IconButton(onClick = onMoveUp, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "上移", tint = palette.mutedText.copy(alpha = 0.65f), modifier = Modifier.size(14.dp))
                            }
                        }
                        if (canMoveDown) {
                            IconButton(onClick = onMoveDown, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "下移", tint = palette.mutedText.copy(alpha = 0.65f), modifier = Modifier.size(14.dp))
                            }
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "删除块", tint = palette.mutedText.copy(alpha = 0.55f), modifier = Modifier.size(14.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = block.text,
                    onValueChange = onTextChange,
                    placeholder = {
                        Text(
                            text = "开始书写... 输入 [[笔记名]] 自动建立双向链接",
                            color = palette.mutedText.copy(alpha = 0.65f),
                            fontSize = 15.sp
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 25.sp
                    ),
                    minLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    MangaCard(containerColor = cardPaperColor, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            CapsulePill(label = typeTitle, accentColor = typeColor)
            if (block.isCachedLocally()) {
                Spacer(Modifier.width(6.dp))
                CapsulePill(label = "已入胶囊", accentColor = palette.radarGreen)
            }
            Spacer(Modifier.weight(1f))
            if (canMoveUp) {
                IconButton(onClick = onMoveUp, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "上移", modifier = Modifier.size(16.dp))
                }
            }
            if (canMoveDown) {
                IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = "下移", modifier = Modifier.size(16.dp))
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "删除块", tint = palette.mutedText, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(Modifier.height(8.dp))

        when (block.type) {
            BlockType.TEXT -> {
                OutlinedTextField(
                    value = block.text,
                    onValueChange = onTextChange,
                    placeholder = { Text("自由记录想法，输入 [[笔记名]] 自动生成双向链接...", color = palette.mutedText) },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.gokuOrange,
                        unfocusedBorderColor = palette.inkBorder.copy(alpha = 0.2f),
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            BlockType.CHECKLIST -> {
                val doneCount = block.checklistItems.count { it.checked }
                val totalCount = block.checklistItems.size.coerceAtLeast(1)
                val progress = doneCount.toFloat() / totalCount.toFloat()

                OutlinedTextField(
                    value = block.displayName,
                    onValueChange = onDisplayNameChange,
                    singleLine = true,
                    placeholder = { Text("清单标题...", color = palette.mutedText) },
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.radarGreen,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LinearProgressIndicator(
                    progress = { progress },
                    color = palette.radarGreen,
                    trackColor = palette.radarGreen.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    block.checklistItems.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = item.checked,
                                onCheckedChange = { onToggleChecklistItem(item.id) },
                                colors = CheckboxDefaults.colors(checkedColor = palette.radarGreen)
                            )
                            OutlinedTextField(
                                value = item.text,
                                onValueChange = { onUpdateChecklistItemText(item.id, it) },
                                placeholder = { Text("输入待办事项...", fontSize = 13.sp, color = palette.mutedText) },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (item.checked) palette.mutedText else MaterialTheme.colorScheme.onSurface
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.radarGreen,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteChecklistItem(item.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "删除项", modifier = Modifier.size(15.dp), tint = palette.mutedText)
                            }
                        }
                    }
                }
                TextButton(onClick = onAddChecklistItem) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("添加待办项", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            BlockType.TOGGLE -> {
                var expanded by remember(block.id) { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.dragonGold.copy(alpha = if (palette.isDark) 0.15f else 0.12f),
                    border = BorderStroke(1.dp, palette.dragonGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = { expanded = !expanded },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "展开/收起",
                                    tint = palette.gokuOrange
                                )
                            }
                            OutlinedTextField(
                                value = block.displayName,
                                onValueChange = onDisplayNameChange,
                                singleLine = true,
                                placeholder = { Text("折叠标题...", color = palette.mutedText) },
                                textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.gokuOrange,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (expanded) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = block.text,
                                onValueChange = onTextChange,
                                minLines = 3,
                                placeholder = { Text("在这里放入需要折叠收纳的详细内容...", color = palette.mutedText) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.gokuOrange,
                                    unfocusedBorderColor = palette.inkBorder.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (block.text.isNotBlank()) {
                            Text(
                                text = "已折叠 ${block.text.length} 字（点击左侧箭头展开）",
                                fontSize = 11.sp,
                                color = palette.mutedText,
                                modifier = Modifier.padding(start = 36.dp, top = 2.dp)
                            )
                        }
                    }
                }
            }

            BlockType.CALLOUT -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.gokuOrange.copy(alpha = if (palette.isDark) 0.18f else 0.11f),
                    border = BorderStroke(1.6.dp, palette.gokuOrange),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Bolt,
                                contentDescription = null,
                                tint = palette.gokuOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            OutlinedTextField(
                                value = block.displayName,
                                onValueChange = onDisplayNameChange,
                                singleLine = true,
                                placeholder = { Text("高亮标题（如：关键洞察）", fontSize = 13.sp) },
                                textStyle = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    color = palette.gokuOrange
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.gokuOrange,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = block.text,
                            onValueChange = onTextChange,
                            minLines = 2,
                            placeholder = { Text("写下最值钱的核心结论、金句或警告...", color = palette.mutedText) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.gokuOrange,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            BlockType.CODE -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0E1525),
                    border = BorderStroke(1.2.dp, palette.kameBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = block.displayName,
                                onValueChange = onDisplayNameChange,
                                singleLine = true,
                                placeholder = { Text("语言（如 python / bash）", color = Color(0xFF8A99B8), fontSize = 12.sp) },
                                textStyle = MaterialTheme.typography.labelMedium.copy(
                                    color = palette.dragonGold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.dragonGold,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(block.text))
                                Toast.makeText(context, "代码已复制到剪贴板", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "复制代码", tint = palette.radarGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                        OutlinedTextField(
                            value = block.text,
                            onValueChange = onTextChange,
                            minLines = 4,
                            placeholder = { Text("// 输入代码或命令...", color = Color(0xFF6B7B9C), fontFamily = FontFamily.Monospace) },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = Color(0xFFE6EDF7),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.5.sp
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.radarGreen,
                                unfocusedBorderColor = Color(0xFF233252)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            BlockType.MINDMAP -> {
                val root = block.mindMapRoot ?: MindMapEngine.createDefaultRoot(block.displayName)
                MindMapBlockCardBody(
                    root = root,
                    onUpdateRoot = onUpdateMindMapRoot
                )
            }

            BlockType.DRAWING -> {
                DrawingBlockCardBody(
                    strokes = block.drawingStrokes,
                    onSaveStrokes = onUpdateDrawingStrokes
                )
            }

            BlockType.LOCAL_TEXT_FILE -> {
                LocalTextFileBlockBody(
                    block = block,
                    onCache = onCache,
                    onOpenExternal = onOpenExternal,
                    onLoadTextPreview = onLoadTextPreview
                )
            }

            BlockType.IMAGE -> {
                AsyncImage(
                    model = toMediaUri(block.effectiveSource()),
                    contentDescription = block.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 320.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPreviewImage)
                )
                Spacer(Modifier.height(6.dp))
                MediaFooterActions(block, onTextChange, onCache, onOpenExternal)
            }

            BlockType.AUDIO -> {
                InlineAudioPlayer(source = block.effectiveSource(), title = block.displayName)
                Spacer(Modifier.height(6.dp))
                MediaFooterActions(block, onTextChange, onCache, onOpenExternal)
            }

            BlockType.VIDEO -> {
                InlineVideoPlayer(source = block.effectiveSource(), title = block.displayName)
                Spacer(Modifier.height(6.dp))
                MediaFooterActions(block, onTextChange, onCache, onOpenExternal)
            }

            BlockType.LOCAL_FILE -> {
                FileAttachmentBox(
                    icon = Icons.AutoMirrored.Filled.InsertDriveFile,
                    title = block.displayName.ifBlank { "未知文件" },
                    subtitle = listOfNotNull(
                        block.mimeType.takeIf { it.isNotBlank() },
                        MediaClassifier.formatFileSize(block.fileSizeBytes).takeIf { it.isNotBlank() }
                    ).joinToString("  •  "),
                    accent = palette.dragonGold
                )
                Spacer(Modifier.height(6.dp))
                MediaFooterActions(block, onTextChange, onCache, onOpenExternal)
            }

            BlockType.WEB_RESOURCE -> {
                FileAttachmentBox(
                    icon = Icons.Default.Link,
                    title = block.displayName.ifBlank { block.uri },
                    subtitle = block.uri,
                    accent = palette.capsuleCyan
                )
                if (block.previewSnippet.isNotBlank() && block.previewSnippet != block.uri) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = block.previewSnippet,
                        fontSize = 12.sp,
                        color = palette.mutedText,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                MediaFooterActions(block, onTextChange, onCache, onOpenExternal)
            }
        }
    }
}

@Composable
private fun LocalTextFileBlockBody(
    block: NoteBlock,
    onCache: () -> Unit,
    onOpenExternal: () -> Unit,
    onLoadTextPreview: suspend (String) -> String
) {
    val palette = LocalDragonPalette.current
    var expanded by remember(block.id) { mutableStateOf(false) }
    var fullText by remember(block.id, block.effectiveSource()) { mutableStateOf(block.previewSnippet) }

    LaunchedEffect(expanded, block.effectiveSource()) {
        if (expanded) {
            fullText = onLoadTextPreview(block.effectiveSource())
        }
    }

    FileAttachmentBox(
        icon = Icons.Default.Description,
        title = block.displayName.ifBlank { "文本文件" },
        subtitle = listOfNotNull(
            MediaClassifier.extractExtension(block.displayName).uppercase().takeIf { it.isNotBlank() },
            MediaClassifier.formatFileSize(block.fileSizeBytes).takeIf { it.isNotBlank() }
        ).joinToString("  •  "),
        accent = palette.kameBlue
    )

    Spacer(Modifier.height(8.dp))

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (palette.isDark) Color(0xFF0A0F1A) else Color(0xFFF7F2E7),
        border = BorderStroke(1.dp, palette.inkBorder.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            val shown = fullText.ifBlank { "点击展开读取本地文本内容..." }
            if (expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(text = shown, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp)
                }
            } else {
                Text(
                    text = shown,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (expanded) "▲ 点击收起预览" else "▼ 点击展开全文预览",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.gokuOrange
            )
        }
    }

    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!block.isCachedLocally()) {
            TextButton(onClick = onCache) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("收入胶囊托管", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        TextButton(onClick = onOpenExternal) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("系统打开", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FileAttachmentBox(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color
) {
    val palette = LocalDragonPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = if (palette.isDark) 0.18f else 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaFooterActions(
    block: NoteBlock,
    onTextChange: (String) -> Unit,
    onCache: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val palette = LocalDragonPalette.current
    OutlinedTextField(
        value = block.text,
        onValueChange = onTextChange,
        singleLine = true,
        placeholder = { Text("给这个胶囊加一句备注...", fontSize = 12.sp, color = palette.mutedText) },
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.gokuOrange,
            unfocusedBorderColor = palette.inkBorder.copy(alpha = 0.18f)
        ),
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(4.dp))
    HorizontalDivider(color = palette.inkBorder.copy(alpha = 0.1f))
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!block.isCachedLocally()) {
            TextButton(onClick = onCache) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (block.isRemote) "离线下载到胶囊" else "收入胶囊拷贝",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Icon(Icons.Default.CloudDone, contentDescription = null, tint = palette.radarGreen, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("已离线托管", fontSize = 12.sp, color = palette.radarGreen, fontWeight = FontWeight.Bold)
            }
        }

        TextButton(onClick = onOpenExternal) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (block.isRemote && !block.isCachedLocally()) "浏览器打开" else "外部打开",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
