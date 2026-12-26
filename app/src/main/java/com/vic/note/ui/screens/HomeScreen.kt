package com.vic.note.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.model.CapsuleNote
import com.vic.note.model.DragonImportanceLevel
import com.vic.note.model.NoteSortMode
import com.vic.note.ui.HomeQuickFilter
import com.vic.note.ui.VicNoteUiState
import com.vic.note.ui.components.CleanCapsuleCard
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.DragonRadarIcon
import com.vic.note.ui.theme.LocalDragonPalette

/**
 * Tab 1: Minimalist, high-breathing-room Capsules Home Screen.
 * Top stays ultra-clean so the HD Dragon Ball character backdrop shines through.
 */
@Composable
fun HomeScreen(
    state: VicNoteUiState,
    onJumpToRadarSearch: () -> Unit,
    onSelectSortMode: (NoteSortMode) -> Unit,
    onSelectHomeFilter: (HomeQuickFilter) -> Unit,
    onCycleCharacterNow: () -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onChangeNoteStar: (String, Int) -> Unit,
    onExportNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val palette = LocalDragonPalette.current
    var showSortMenu by remember { mutableStateOf(false) }
    var actionNote by remember { mutableStateOf<CapsuleNote?>(null) }
    var starPickerNote by remember { mutableStateOf<CapsuleNote?>(null) }
    var confirmDeleteNote by remember { mutableStateOf<CapsuleNote?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Ultra-clean Header: Brand + Scouter Power Level + Search & Sort only
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onCycleCharacterNow() }
            ) {
                DragonBallBadge(stars = 4, size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Vic Note",
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "战力 ${state.powerLevel}  •  守护：${state.activeFighter.displayName}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.gokuOrange
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = palette.cardSurface.copy(alpha = 0.80f),
                border = BorderStroke(1.2.dp, palette.inkBorder.copy(alpha = 0.55f))
            ) {
                IconButton(onClick = onJumpToRadarSearch, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "龙珠雷达搜索",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Box {
                Surface(
                    shape = CircleShape,
                    color = palette.cardSurface.copy(alpha = 0.80f),
                    border = BorderStroke(1.2.dp, palette.inkBorder.copy(alpha = 0.55f))
                ) {
                    IconButton(onClick = { showSortMenu = true }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "排序",
                            tint = if (state.sortMode == NoteSortMode.IMPORTANCE_DESC) palette.gokuOrange else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "按最新更新时间" + if (state.sortMode == NoteSortMode.UPDATED_DESC) " ✓" else "",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        onClick = {
                            showSortMenu = false
                            onSelectSortMode(NoteSortMode.UPDATED_DESC)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "按七龙珠重要度 (7★→1★)" + if (state.sortMode == NoteSortMode.IMPORTANCE_DESC) " ✓" else "",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        onClick = {
                            showSortMenu = false
                            onSelectSortMode(NoteSortMode.IMPORTANCE_DESC)
                        }
                    )
                }
            }
        }

        // Minimal 3-Pill Filter Row (leaving upper canvas crisp & open)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            HomeQuickFilter.entries.forEach { filter ->
                val selected = state.homeFilter == filter
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) palette.gokuOrange else palette.cardSurface.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.3.dp,
                        if (selected) palette.inkBorder else palette.inkBorder.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.clickable { onSelectHomeFilter(filter) }
                ) {
                    Text(
                        text = filter.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        val list = state.homeNotes
        if (list.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSurface.copy(alpha = 0.80f),
                    border = BorderStroke(1.3.dp, palette.inkBorder.copy(alpha = 0.6f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
                    ) {
                        DragonRadarIcon(size = 48.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("当前分组还没有胶囊笔记", fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(4.dp))
                        Text("点击右下角四星龙珠 + 立刻记录", fontSize = 12.sp, color = palette.mutedText)
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(11.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(list, key = { it.id }) { note ->
                    CleanCapsuleCard(
                        note = note,
                        onClick = { onOpenNote(note.id) },
                        onLongClick = { actionNote = note }
                    )
                }
            }
        }
    }

    // Long-press Quick Action Dialog (keeps cards ultra-clean)
    actionNote?.let { target ->
        AlertDialog(
            onDismissRequest = { actionNote = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DragonBallBadge(stars = target.starCount, size = 24.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(target.title.ifBlank { "未命名胶囊" }, fontWeight = FontWeight.Black, maxLines = 1)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionRowItem(Icons.Default.PushPin, if (target.pinned) "取消置顶" else "置顶胶囊") {
                        onTogglePin(target.id)
                        actionNote = null
                    }
                    ActionRowItem(Icons.Default.Star, "修改七龙珠重要度等级") {
                        actionNote = null
                        starPickerNote = target
                    }
                    ActionRowItem(Icons.Default.IosShare, "导出 PDF / MD / HTML / TXT / ZIP") {
                        onExportNote(target.id)
                        actionNote = null
                    }
                    ActionRowItem(Icons.Default.DeleteOutline, "销毁这颗胶囊", tint = palette.starRed) {
                        actionNote = null
                        confirmDeleteNote = target
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionNote = null }) { Text("关闭") }
            }
        )
    }

    starPickerNote?.let { target ->
        AlertDialog(
            onDismissRequest = { starPickerNote = null },
            title = { Text("设置七龙珠重要度", fontWeight = FontWeight.Black) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    DragonImportanceLevel.entries.reversed().forEach { level ->
                        val selected = target.starCount == level.stars
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) level.accentColor().copy(alpha = 0.2f) else palette.cardSurface,
                            border = BorderStroke(1.2.dp, if (selected) level.accentColor() else palette.inkBorder.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChangeNoteStar(target.id, level.stars)
                                    starPickerNote = null
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                DragonBallBadge(stars = level.stars, size = 28.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("${level.ballName} · ${level.rankTitle}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                    Text(level.description, fontSize = 11.sp, color = palette.mutedText)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { starPickerNote = null }) { Text("取消") }
            }
        )
    }

    confirmDeleteNote?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteNote = null },
            title = { Text("销毁胶囊笔记？", fontWeight = FontWeight.Black) },
            text = { Text("将同时删除「${target.title.ifBlank { "未命名胶囊" }}」及其离线托管附件，无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteNote(target.id)
                    confirmDeleteNote = null
                }) {
                    Text("确认销毁", color = palette.starRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteNote = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun ActionRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val color = tint ?: MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
    }
}
