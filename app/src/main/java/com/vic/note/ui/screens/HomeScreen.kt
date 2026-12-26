package com.vic.note.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Wallpaper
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.data.DayActivity
import com.vic.note.data.NoteTemplateType
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.DragonImportanceLevel
import com.vic.note.model.NoteSortMode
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
    onToggleSortMode: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenBackdropStudio: () -> Unit,
    onCycleCharacterNow: () -> Unit,
    onQuickCapture: (String) -> Unit,
    onOpenTodayDaily: () -> Unit,
    onOpenRandomReview: () -> Unit,
    onCreateFromTemplate: (NoteTemplateType) -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val palette = LocalDragonPalette.current
    var pendingDeleteNote by remember { mutableStateOf<CapsuleNote?>(null) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var quickInput by remember { mutableStateOf("") }

    Scaffold(
        containerColor = if (state.backdropConfig.enabled) Color.Transparent else palette.paperBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.kameBlue.copy(alpha = 0.95f),
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onCycleCharacterNow() }
                    ) {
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
                                text = if (state.backdropConfig.enabled) {
                                    "当前战士：${state.activeFighter.displayName}（点我切换）"
                                } else {
                                    "CAPSULE MULTIMODAL VAULT v0.3"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.dragonGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenBackdropStudio) {
                        Icon(
                            imageVector = Icons.Default.Wallpaper,
                            contentDescription = "龙珠人物背景工坊",
                            tint = palette.gokuOrange
                        )
                    }
                    IconButton(onClick = onOpenTodayDaily) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "今日修炼日记",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onOpenRandomReview) {
                        Icon(
                            imageVector = Icons.Default.Casino,
                            contentDescription = "随机回顾",
                            tint = palette.radarGreen
                        )
                    }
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
                onClick = { showTemplatePicker = true },
                containerColor = palette.gokuOrange,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.navigationBarsPadding(),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("新建胶囊", fontWeight = FontWeight.ExtraBold) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Flomo-style Instant Thought Capture Bar
            item(key = "quick_capture") {
                MangaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = palette.gokuOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "闪电闪念（支持 #标签、[[双链]] 或直接贴网址）",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.gokuOrange
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = quickInput,
                            onValueChange = { quickInput = it },
                            placeholder = {
                                Text(
                                    text = "想到什么立刻记... 例：#灵感 研究一下 [[新项目]]",
                                    fontSize = 13.sp,
                                    color = palette.mutedText
                                )
                            },
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.gokuOrange,
                                unfocusedBorderColor = palette.inkBorder.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (quickInput.isNotBlank()) palette.gokuOrange else palette.mutedText.copy(alpha = 0.25f),
                            border = BorderStroke(1.3.dp, palette.inkBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(enabled = quickInput.isNotBlank()) {
                                    onQuickCapture(quickInput)
                                    quickInput = ""
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "发射闪念",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 2. Flomo + Dragon Ball 28-Day Energy Heatmap Strip
            item(key = "heatmap") {
                EnergyHeatmapStrip(
                    activities = state.activityHeatmap,
                    totalNotes = state.notes.size,
                    onDailyClick = onOpenTodayDaily,
                    onRandomClick = onOpenRandomReview
                )
            }

            // 3. Dragon Radar Search Bar
            item(key = "search_bar") {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "龙珠雷达：搜标题 / 文本 / 待办 / 文件名 / 网址...",
                            fontSize = 13.sp,
                            color = palette.mutedText
                        )
                    },
                    leadingIcon = { DragonRadarIcon(size = 26.dp) },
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
            }

            // 4. Sort Toggle + 7-Tier Dragon Ball Importance Filter Strip (7-Star to 1-Star)
            item(key = "star_filter") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (state.sortMode == NoteSortMode.IMPORTANCE_DESC) palette.gokuOrange else palette.kameBlue,
                        border = BorderStroke(1.3.dp, palette.inkBorder),
                        modifier = Modifier.clickable { onToggleSortMode() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = state.sortMode.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val allSelected = state.starFilter == null
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (allSelected) palette.kameBlue else palette.cardSurface.copy(alpha = 0.92f),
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

                    DragonImportanceLevel.entries.reversed().forEach { level ->
                        val selected = state.starFilter == level.stars
                        val accent = level.accentColor()
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) accent else palette.cardSurface.copy(alpha = 0.92f),
                            border = BorderStroke(
                                1.3.dp,
                                if (selected) palette.inkBorder else accent.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.clickable { onStarFilterChange(level.stars) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                DragonBallBadge(stars = level.stars, size = 18.dp)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${level.stars}星·${level.rankTitle}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 5. Filtered Notes List
            val list = state.filteredNotes
            if (list.isEmpty()) {
                item(key = "empty") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            DragonRadarIcon(size = 60.dp)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "雷达范围内暂无胶囊笔记",
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.mutedText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "顶部发条闪念，或点右下角【新建胶囊】选用模板",
                                fontSize = 12.sp,
                                color = palette.mutedText
                            )
                        }
                    }
                }
            } else {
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

    // Notion-style Template Picker Dialog
    if (showTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showTemplatePicker = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.gokuOrange)
                    Spacer(Modifier.width(6.dp))
                    Text("选择万能胶囊模板", fontWeight = FontWeight.Black)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoteTemplateType.entries.forEach { tpl ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.3.dp, palette.inkBorder.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showTemplatePicker = false
                                    onCreateFromTemplate(tpl)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                DragonBallBadge(stars = tpl.defaultStars, size = 28.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(tpl.label, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                    Text(tpl.subtitle, fontSize = 11.sp, color = palette.mutedText)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplatePicker = false }) { Text("取消") }
            }
        )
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
                TextButton(onClick = { pendingDeleteNote = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun EnergyHeatmapStrip(
    activities: List<DayActivity>,
    totalNotes: Int,
    onDailyClick: () -> Unit,
    onRandomClick: () -> Unit
) {
    val palette = LocalDragonPalette.current
    val activeDays = remember(activities) { activities.count { it.count > 0 } }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.3.dp, palette.inkBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "28天修炼热力  •  活跃 ${activeDays} 天 / 共 ${totalNotes} 颗胶囊",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.mutedText,
                    modifier = Modifier.weight(1f)
                )
                CapsulePill(label = "今日日记", accentColor = palette.kameBlue, onClick = onDailyClick)
                Spacer(Modifier.width(6.dp))
                CapsulePill(label = "随机回顾", accentColor = palette.radarGreen, onClick = onRandomClick)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                activities.forEach { day ->
                    val cellColor = when {
                        day.count == 0 -> palette.mutedText.copy(alpha = if (palette.isDark) 0.16f else 0.12f)
                        day.count == 1 -> palette.radarGreen.copy(alpha = 0.65f)
                        day.count == 2 -> palette.dragonGold
                        else -> palette.gokuOrange
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(cellColor)
                            .border(0.5.dp, palette.inkBorder.copy(alpha = 0.12f), RoundedCornerShape(3.dp))
                    )
                }
            }
        }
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
        note.blocks.firstOrNull {
            (it.type == BlockType.TEXT || it.type == BlockType.CALLOUT || it.type == BlockType.TOGGLE) && it.text.isNotBlank()
        }?.text
            ?: note.blocks.firstOrNull { it.displayName.isNotBlank() }?.displayName
            ?: "空白胶囊，点击进入编辑..."
    }

    val todoSummary = remember(note.blocks) {
        val items = note.blocks.filter { it.type == BlockType.CHECKLIST }.flatMap { it.checklistItems }
        if (items.isEmpty()) null else "${items.count { it.checked }}/${items.size}"
    }

    val counts = remember(note.blocks) {
        mapOf(
            BlockType.CODE to note.blocks.count { it.type == BlockType.CODE },
            BlockType.LOCAL_TEXT_FILE to note.blocks.count { it.type == BlockType.LOCAL_TEXT_FILE },
            BlockType.IMAGE to note.blocks.count { it.type == BlockType.IMAGE },
            BlockType.AUDIO to note.blocks.count { it.type == BlockType.AUDIO },
            BlockType.VIDEO to note.blocks.count { it.type == BlockType.VIDEO },
            BlockType.LOCAL_FILE to note.blocks.count { it.type == BlockType.LOCAL_FILE },
            BlockType.WEB_RESOURCE to note.blocks.count { it.type == BlockType.WEB_RESOURCE }
        )
    }

    val level = remember(note.starCount) { DragonImportanceLevel.fromStars(note.starCount) }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${level.ballName}·${level.rankTitle}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = level.accentColor()
                    )
                    Text(
                        text = "  •  $dateText" + if (note.pinned) "  •  已置顶" else "",
                        fontSize = 11.sp,
                        color = if (note.pinned) palette.gokuOrange else palette.mutedText,
                        fontWeight = if (note.pinned) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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

        val hasBadges = todoSummary != null || counts.values.any { it > 0 } || note.tags.isNotEmpty()
        if (hasBadges) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (todoSummary != null) {
                    CapsulePill("待办 $todoSummary", palette.radarGreen)
                }
                if ((counts[BlockType.CODE] ?: 0) > 0) {
                    CapsulePill("代码×${counts[BlockType.CODE]}", palette.kameBlue)
                }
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
