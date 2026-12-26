package com.vic.note.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vic.note.data.MediaClassifier
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.NoteBlock
import com.vic.note.ui.components.CapsulePill
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.FullscreenImageDialog
import com.vic.note.ui.components.InlineAudioPlayer
import com.vic.note.ui.components.InlineVideoPlayer
import com.vic.note.ui.components.MangaCard
import com.vic.note.ui.components.toMediaUri
import com.vic.note.ui.theme.LocalDragonPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    note: CapsuleNote,
    busyMessage: String?,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onStarCountChange: (Int) -> Unit,
    onTogglePin: () -> Unit,
    onDeleteNote: () -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onAddTextBlock: () -> Unit,
    onUpdateBlockText: (String, String) -> Unit,
    onMoveBlock: (String, Int) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onPickLocalUri: (Uri) -> Unit,
    onAddWebUrl: (String) -> Unit,
    onCacheBlock: (String) -> Unit,
    onOpenExternal: (NoteBlock) -> Unit,
    onLoadTextPreview: suspend (String) -> String
) {
    val palette = LocalDragonPalette.current

    var showStarPicker by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showWebDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var previewImageBlock by remember { mutableStateOf<NoteBlock?>(null) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickLocalUri(uri)
    }

    Scaffold(
        containerColor = palette.paperBackground,
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.kameBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { showStarPicker = true }
                    ) {
                        DragonBallBadge(stars = note.starCount, size = 28.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${note.starCount}星胶囊",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.dragonGold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "置顶",
                            tint = if (note.pinned) palette.gokuOrange else Color.White.copy(alpha = 0.75f)
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "删除")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = palette.cardSurface,
                border = BorderStroke(1.5.dp, palette.inkBorder),
                shadowElevation = 8.dp
            ) {
                Column {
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
                        InsertActionChip(
                            icon = Icons.Default.TextFields,
                            label = "文字",
                            accent = palette.kameBlue,
                            onClick = onAddTextBlock
                        )
                        InsertActionChip(
                            icon = Icons.Default.Image,
                            label = "图片",
                            accent = palette.gokuOrange,
                            onClick = { openDocumentLauncher.launch(arrayOf("image/*")) }
                        )
                        InsertActionChip(
                            icon = Icons.Default.AudioFile,
                            label = "音频",
                            accent = palette.radarGreen,
                            onClick = { openDocumentLauncher.launch(arrayOf("audio/*")) }
                        )
                        InsertActionChip(
                            icon = Icons.Default.VideoFile,
                            label = "视频",
                            accent = palette.starRed,
                            onClick = { openDocumentLauncher.launch(arrayOf("video/*")) }
                        )
                        InsertActionChip(
                            icon = Icons.AutoMirrored.Filled.InsertDriveFile,
                            label = "任意文件",
                            accent = palette.dragonGold,
                            onClick = { openDocumentLauncher.launch(arrayOf("*/*")) }
                        )
                        InsertActionChip(
                            icon = Icons.Default.Link,
                            label = "网络文件/链接",
                            accent = palette.capsuleCyan,
                            onClick = { showWebDialog = true }
                        )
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
            // Title & Tags Header Card
            item(key = "header") {
                MangaCard(modifier = Modifier.fillMaxWidth()) {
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
                }
            }

            // Content Blocks
            itemsIndexed(note.blocks, key = { _, block -> block.id }) { index, block ->
                BlockCardItem(
                    block = block,
                    canMoveUp = index > 0,
                    canMoveDown = index < note.blocks.lastIndex,
                    onTextChange = { onUpdateBlockText(block.id, it) },
                    onMoveUp = { onMoveBlock(block.id, -1) },
                    onMoveDown = { onMoveBlock(block.id, 1) },
                    onDelete = { onDeleteBlock(block.id) },
                    onCache = { onCacheBlock(block.id) },
                    onOpenExternal = { onOpenExternal(block) },
                    onPreviewImage = { previewImageBlock = block },
                    onLoadTextPreview = onLoadTextPreview
                )
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // 1..7 Dragon Ball Star Picker Dialog
    if (showStarPicker) {
        AlertDialog(
            onDismissRequest = { showStarPicker = false },
            title = { Text("选择龙珠星级", fontWeight = FontWeight.Black) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (star in 1..7) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (note.starCount == star) palette.gokuOrange.copy(alpha = 0.2f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onStarCountChange(star)
                                    showStarPicker = false
                                }
                                .padding(8.dp)
                        ) {
                            DragonBallBadge(stars = star, size = 40.dp)
                            Spacer(Modifier.height(4.dp))
                            Text("${star}星", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStarPicker = false }) { Text("关闭") }
            }
        )
    }

    // Add Tag Dialog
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

    // Add Web URL Dialog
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
                    if (trimmed.isNotEmpty()) {
                        onAddWebUrl(trimmed)
                    }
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

    // Delete Note Confirmation
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("销毁当前胶囊笔记？", fontWeight = FontWeight.Black) },
            text = { Text("删除后将无法恢复，包括已离线缓存的附件副本。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteNote()
                }) {
                    Text("确认销毁", color = palette.starRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    // Fullscreen Image Viewer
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
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = if (palette.isDark) 0.25f else 0.13f),
        border = BorderStroke(1.3.dp, accent),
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
                fontWeight = FontWeight.ExtraBold,
                color = if (palette.isDark) Color.White else palette.inkBorder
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
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onCache: () -> Unit,
    onOpenExternal: () -> Unit,
    onPreviewImage: () -> Unit,
    onLoadTextPreview: suspend (String) -> String
) {
    val palette = LocalDragonPalette.current
    val (typeTitle, typeColor) = when (block.type) {
        BlockType.TEXT -> "文字块" to palette.kameBlue
        BlockType.LOCAL_TEXT_FILE -> "本地文本文件" to palette.kameBlue
        BlockType.IMAGE -> (if (block.isRemote) "网络图片" else "本地图片") to palette.gokuOrange
        BlockType.AUDIO -> (if (block.isRemote) "网络音频" else "本地音频") to palette.radarGreen
        BlockType.VIDEO -> (if (block.isRemote) "网络视频" else "本地视频") to palette.starRed
        BlockType.LOCAL_FILE -> "本地文件附件" to palette.dragonGold
        BlockType.WEB_RESOURCE -> "网络文件 / 链接" to palette.capsuleCyan
    }

    MangaCard(modifier = Modifier.fillMaxWidth()) {
        // Block Header Toolbar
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
                Icon(
                    Icons.Default.Close,
                    contentDescription = "删除块",
                    tint = palette.mutedText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (block.type) {
            BlockType.TEXT -> {
                OutlinedTextField(
                    value = block.text,
                    onValueChange = onTextChange,
                    placeholder = { Text("在这里自由记录想法、笔记或代码...", color = palette.mutedText) },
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
                MediaFooterActions(
                    block = block,
                    onTextChange = onTextChange,
                    onCache = onCache,
                    onOpenExternal = onOpenExternal
                )
            }

            BlockType.AUDIO -> {
                InlineAudioPlayer(
                    source = block.effectiveSource(),
                    title = block.displayName
                )
                Spacer(Modifier.height(6.dp))
                MediaFooterActions(
                    block = block,
                    onTextChange = onTextChange,
                    onCache = onCache,
                    onOpenExternal = onOpenExternal
                )
            }

            BlockType.VIDEO -> {
                InlineVideoPlayer(
                    source = block.effectiveSource(),
                    title = block.displayName
                )
                Spacer(Modifier.height(6.dp))
                MediaFooterActions(
                    block = block,
                    onTextChange = onTextChange,
                    onCache = onCache,
                    onOpenExternal = onOpenExternal
                )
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
                MediaFooterActions(
                    block = block,
                    onTextChange = onTextChange,
                    onCache = onCache,
                    onOpenExternal = onOpenExternal
                )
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
                MediaFooterActions(
                    block = block,
                    onTextChange = onTextChange,
                    onCache = onCache,
                    onOpenExternal = onOpenExternal
                )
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
                    Text(
                        text = shown,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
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
                Icon(
                    Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = palette.radarGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("已离线托管", fontSize = 12.sp, color = palette.radarGreen, fontWeight = FontWeight.Bold)
            }
        }

        TextButton(onClick = onOpenExternal) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (block.isRemote && !block.isCachedLocally()) "浏览器打开" else "外部打开", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
