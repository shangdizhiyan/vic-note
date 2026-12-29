package com.vic.note.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.model.CapsuleNote
import com.vic.note.model.DragonImportanceLevel
import com.vic.note.model.NoteSortMode
import com.vic.note.ui.VicNoteUiState
import com.vic.note.ui.components.CleanCapsuleCard
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.DragonRadarIcon
import com.vic.note.ui.theme.LocalDragonPalette

/**
 * Tab 1: Easy Notes inspired Capsules Home Screen.
 * Clean header + horizontal custom category tabs + 2-column Masonry Grid / List toggle + HD Dragon Ball backdrop.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: VicNoteUiState,
    onJumpToRadarSearch: () -> Unit,
    onToggleMasonryGrid: () -> Unit,
    onOpenTrashBin: () -> Unit,
    onSelectSortMode: (NoteSortMode) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onCycleCharacterNow: () -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRequestToggleLock: (String) -> Unit,
    onChangeNoteStar: (String, Int) -> Unit,
    onExportNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val palette = LocalDragonPalette.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var deleteCategoryTarget by remember { mutableStateOf<String?>(null) }
    var actionNote by remember { mutableStateOf<CapsuleNote?>(null) }
    var starPickerNote by remember { mutableStateOf<CapsuleNote?>(null) }
    var confirmDeleteNote by remember { mutableStateOf<CapsuleNote?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Refined Editorial Header: Generous whitespace, understated title, clean ghost buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onCycleCharacterNow() }
            ) {
                DragonBallBadge(stars = 4, size = 28.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Vic Note",
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        letterSpacing = (-0.4).sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.activeNotes.size} 篇笔记 · ${state.activeFighter.displayName}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.mutedText
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.72f else 0.85f),
                border = BorderStroke(0.7.dp, palette.inkBorder)
            ) {
                IconButton(onClick = onToggleMasonryGrid, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (state.easyPrefs.isMasonryGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = "切换瀑布流/列表视图",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.72f else 0.85f),
                border = BorderStroke(0.7.dp, palette.inkBorder)
            ) {
                IconButton(onClick = onJumpToRadarSearch, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "龙珠雷达搜索",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Box {
                Surface(
                    shape = CircleShape,
                    color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.72f else 0.85f),
                    border = BorderStroke(0.7.dp, palette.inkBorder)
                ) {
                    IconButton(onClick = { showSortMenu = true }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "排序与回收站",
                            tint = if (state.sortMode == NoteSortMode.IMPORTANCE_DESC) palette.gokuOrange else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                            modifier = Modifier.size(19.dp)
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
                    DropdownMenuItem(
                        text = {
                            val trashCnt = state.trashedNotes.size
                            Text(
                                text = if (trashCnt > 0) "🗑️ 回收站 ($trashCnt 篇可恢复)" else "🗑️ 回收站（空）",
                                fontWeight = FontWeight.Bold,
                                color = if (trashCnt > 0) palette.starRed else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            showSortMenu = false
                            onOpenTrashBin()
                        }
                    )
                }
            }
        }

        // Minimalist Paper Category Notebook Strip (monochrome active pill)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            val selectedBg = MaterialTheme.colorScheme.onBackground
            val selectedFg = MaterialTheme.colorScheme.background
            val unselectedBg = palette.cardSurface.copy(alpha = if (palette.isDark) 0.72f else 0.85f)

            val allSelected = state.selectedCategory == null
            Surface(
                shape = RoundedCornerShape(50),
                color = if (allSelected) selectedBg else unselectedBg,
                border = if (allSelected) null else BorderStroke(0.7.dp, palette.inkBorder),
                modifier = Modifier.clickable { onSelectCategory(null) }
            ) {
                Text(
                    text = "全部 · ${state.activeNotes.size}",
                    fontSize = 12.sp,
                    fontWeight = if (allSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (allSelected) selectedFg else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            state.easyPrefs.categories.forEach { cat ->
                val selected = state.selectedCategory == cat
                val count = state.activeNotes.count { it.category == cat }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) selectedBg else unselectedBg,
                    border = if (selected) null else BorderStroke(0.7.dp, palette.inkBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .combinedClickable(
                            onClick = { onSelectCategory(cat) },
                            onLongClick = { deleteCategoryTarget = cat }
                        )
                ) {
                    Text(
                        text = if (count > 0) "$cat · $count" else cat,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) selectedFg else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = unselectedBg,
                border = BorderStroke(0.7.dp, palette.inkBorder),
                modifier = Modifier.clickable { showAddCategoryDialog = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("分类", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = palette.mutedText)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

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
                    color = palette.cardSurface.copy(alpha = 0.82f),
                    border = BorderStroke(1.3.dp, palette.inkBorder.copy(alpha = 0.6f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
                    ) {
                        DragonRadarIcon(size = 48.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (state.selectedCategory != null) "「${state.selectedCategory}」分类里还没有笔记" else "还没有胶囊笔记",
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("点击右下角四星龙珠 + 立刻记录", fontSize = 12.sp, color = palette.mutedText)
                    }
                }
            }
        } else if (state.easyPrefs.isMasonryGrid) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp,
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 108.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(list, key = { it.id }) { note ->
                    CleanCapsuleCard(
                        note = note,
                        isMasonry = true,
                        onClick = { onOpenNote(note.id) },
                        onLongClick = { actionNote = note }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 108.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(list, key = { it.id }) { note ->
                    CleanCapsuleCard(
                        note = note,
                        isMasonry = false,
                        onClick = { onOpenNote(note.id) },
                        onLongClick = { actionNote = note }
                    )
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        var catInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("新建自定义笔记本分类", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = catInput,
                    onValueChange = { catInput = it },
                    singleLine = true,
                    placeholder = { Text("例如：读书 / 健身 / 创意 / 账本") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (catInput.isNotBlank()) onAddCategory(catInput)
                    showAddCategoryDialog = false
                }) { Text("创建", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text("取消") }
            }
        )
    }

    deleteCategoryTarget?.let { cat ->
        AlertDialog(
            onDismissRequest = { deleteCategoryTarget = null },
            title = { Text("移除分类「$cat」？", fontWeight = FontWeight.Black) },
            text = { Text("仅从分类栏移除，分类下的笔记依然安全保留在「全部」中。") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCategory(cat)
                    deleteCategoryTarget = null
                }) { Text("移除", color = palette.starRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCategoryTarget = null }) { Text("取消") }
            }
        )
    }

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
                    ActionRowItem(Icons.Default.Lock, if (target.locked) "解除隐私密码锁" else "给这篇笔记加密码锁") {
                        onRequestToggleLock(target.id)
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
                    ActionRowItem(Icons.Default.DeleteOutline, "移入回收站（可恢复）", tint = palette.starRed) {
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
            title = { Text("移入回收站？", fontWeight = FontWeight.Black) },
            text = { Text("「${target.title.ifBlank { "未命名胶囊" }}」将移入回收站并取消其定时提醒，可随时在回收站无损恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteNote(target.id)
                    confirmDeleteNote = null
                }) { Text("移入回收站", color = palette.starRed, fontWeight = FontWeight.Bold) }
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
