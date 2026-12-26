package com.vic.note.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.ui.VicNoteUiState
import com.vic.note.ui.components.CapsulePill
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.DragonRadarIcon
import com.vic.note.ui.components.MangaCard
import com.vic.note.ui.theme.LocalDragonPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: VicNoteUiState,
    onSearchChange: (String) -> Unit,
    onStarFilterChange: (Int?) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onCreateNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val palette = LocalDragonPalette.current
    var pendingDeleteNote by remember { mutableStateOf<CapsuleNote?>(null) }

    Scaffold(
        containerColor = palette.paperBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.kameBlue,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DragonBallBadge(stars = 4, size = 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Vic Note",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = Color.White
                            )
                            Text(
                                text = "CAPSULE MULTIMODAL VAULT",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.dragonGold,
                                letterSpacing = 1.1.sp
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onToggleDarkTheme) {
                        Icon(
                            imageVector = if (state.darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "切换日/夜主题",
                            tint = palette.dragonGold
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNote,
                containerColor = palette.gokuOrange,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("新建胶囊", fontWeight = FontWeight.ExtraBold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            // Dragon Radar Search Bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "龙珠雷达：搜标题 / 文本 / 文件名 / 网址...",
                        fontSize = 13.sp,
                        color = palette.mutedText
                    )
                },
                leadingIcon = {
                    DragonRadarIcon(size = 26.dp)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "清除搜索")
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.cardSurface,
                    unfocusedContainerColor = palette.cardSurface,
                    focusedBorderColor = palette.gokuOrange,
                    unfocusedBorderColor = palette.inkBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            // 1..7 Dragon Ball Star Filter Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp)
            ) {
                val allSelected = state.starFilter == null
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (allSelected) palette.kameBlue else palette.cardSurface,
                    border = BorderStroke(1.3.dp, palette.inkBorder),
                    modifier = Modifier.clickable { onStarFilterChange(null) }
                ) {
                    Text(
                        text = "全部 (${state.notes.size})",
                        color = if (allSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                for (star in 1..7) {
                    val selected = state.starFilter == star
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) palette.gokuOrange else palette.cardSurface,
                        border = BorderStroke(1.3.dp, if (selected) palette.inkBorder else palette.inkBorder.copy(alpha = 0.45f)),
                        modifier = Modifier.clickable { onStarFilterChange(star) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            DragonBallBadge(stars = star, size = 18.dp)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${star}星",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val list = state.filteredNotes
            if (list.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 64.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DragonRadarIcon(size = 64.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "雷达范围内暂无胶囊笔记",
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.mutedText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "点击右下角【新建胶囊】装入你的第一条灵感",
                            fontSize = 12.sp,
                            color = palette.mutedText
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 92.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(list, key = { it.id }) { note ->
                        NoteSummaryCard(
                            note = note,
                            onClick = { onOpenNote(note.id) },
                            onTogglePin = { onTogglePin(note.id) },
                            onRequestDelete = { pendingDeleteNote = note }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteNote?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNote = null },
            title = { Text("销毁这颗胶囊笔记？", fontWeight = FontWeight.Black) },
            text = {
                Text("将同时移除「${target.title.ifBlank { "未命名胶囊" }}」以及其内部托管的离线缓存文件，此操作不可撤销。")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteNote(target.id)
                    pendingDeleteNote = null
                }) {
                    Text("确认销毁", color = palette.starRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNote = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteSummaryCard(
    note: CapsuleNote,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val palette = LocalDragonPalette.current
    val dateText = remember(note.updatedAt) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(note.updatedAt))
    }

    val previewText = remember(note.blocks) {
        note.blocks.firstOrNull { it.type == BlockType.TEXT && it.text.isNotBlank() }?.text
            ?: note.blocks.firstOrNull { it.displayName.isNotBlank() }?.displayName
            ?: "空白胶囊，点击进入编辑..."
    }

    val counts = remember(note.blocks) {
        mapOf(
            BlockType.LOCAL_TEXT_FILE to note.blocks.count { it.type == BlockType.LOCAL_TEXT_FILE },
            BlockType.IMAGE to note.blocks.count { it.type == BlockType.IMAGE },
            BlockType.AUDIO to note.blocks.count { it.type == BlockType.AUDIO },
            BlockType.VIDEO to note.blocks.count { it.type == BlockType.VIDEO },
            BlockType.LOCAL_FILE to note.blocks.count { it.type == BlockType.LOCAL_FILE },
            BlockType.WEB_RESOURCE to note.blocks.count { it.type == BlockType.WEB_RESOURCE }
        )
    }

    MangaCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            DragonBallBadge(stars = note.starCount, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = note.title.ifBlank { "未命名胶囊笔记" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateText + if (note.pinned) "  •  已置顶" else "",
                    fontSize = 11.sp,
                    color = if (note.pinned) palette.gokuOrange else palette.mutedText,
                    fontWeight = if (note.pinned) FontWeight.Bold else FontWeight.Normal
                )
            }
            IconButton(onClick = onTogglePin, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = "置顶",
                    tint = if (note.pinned) palette.gokuOrange else palette.mutedText.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onRequestDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "删除",
                    tint = palette.mutedText.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = previewText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        val hasMediaBadges = counts.values.any { it > 0 } || note.tags.isNotEmpty()
        if (hasMediaBadges) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if ((counts[BlockType.LOCAL_TEXT_FILE] ?: 0) > 0) {
                    CapsulePill("文本文件×${counts[BlockType.LOCAL_TEXT_FILE]}", palette.kameBlue)
                }
                if ((counts[BlockType.IMAGE] ?: 0) > 0) {
                    CapsulePill("图片×${counts[BlockType.IMAGE]}", palette.gokuOrange)
                }
                if ((counts[BlockType.AUDIO] ?: 0) > 0) {
                    CapsulePill("音频×${counts[BlockType.AUDIO]}", palette.radarGreen)
                }
                if ((counts[BlockType.VIDEO] ?: 0) > 0) {
                    CapsulePill("视频×${counts[BlockType.VIDEO]}", palette.starRed)
                }
                if ((counts[BlockType.LOCAL_FILE] ?: 0) > 0) {
                    CapsulePill("附件×${counts[BlockType.LOCAL_FILE]}", palette.dragonGold)
                }
                if ((counts[BlockType.WEB_RESOURCE] ?: 0) > 0) {
                    CapsulePill("网络×${counts[BlockType.WEB_RESOURCE]}", palette.capsuleCyan)
                }
                note.tags.forEach { tag ->
                    CapsulePill("#$tag", palette.mutedText)
                }
            }
        }
    }
}
