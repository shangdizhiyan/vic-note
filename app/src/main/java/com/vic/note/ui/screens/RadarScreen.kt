package com.vic.note.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vic.note.data.KnowledgeGraphEngine
import com.vic.note.data.VaultMediaCategory
import com.vic.note.data.VaultMediaItem
import com.vic.note.model.BlockType
import com.vic.note.model.DragonImportanceLevel
import com.vic.note.model.NoteBlock
import com.vic.note.ui.VicNoteUiState
import com.vic.note.ui.components.CapsulePill
import com.vic.note.ui.components.CleanCapsuleCard
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.DragonRadarIcon
import com.vic.note.ui.components.MangaCard
import com.vic.note.ui.components.toMediaUri
import com.vic.note.ui.theme.LocalDragonPalette

/**
 * Tab 2: Dragon Radar Discovery Screen (Bulma's Radar).
 * Unified search + 7-Star Dragon Ball Matrix + Universal Media File Vault + Tag Cloud.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadarScreen(
    state: VicNoteUiState,
    onSearchChange: (String) -> Unit,
    onSelectStar: (Int?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onSelectMediaCategory: (VaultMediaCategory?) -> Unit,
    onClearAllFilters: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenExternalBlock: (NoteBlock) -> Unit
) {
    val palette = LocalDragonPalette.current
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.focusRadarSearchNonce) {
        if (state.focusRadarSearchNonce > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val mediaCounts = remember(state.notes) {
        VaultMediaCategory.entries.associateWith { cat ->
            KnowledgeGraphEngine.collectVaultMedia(state.activeNotes, cat, includeLocked = false).size
        }
    }

    val starCounts = remember(state.notes) {
        DragonImportanceLevel.entries.associateWith { lvl ->
            state.activeNotes.count { it.starCount == lvl.stars }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            DragonRadarIcon(size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("龙珠雷达", fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("全域搜索 · 七星矩阵 · 万能文件柜", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.radarGreen)
            }
        }

        // Radar Search Box
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = { Text("搜标题 / 正文 / 待办 / 文件名 / 网址...", fontSize = 13.sp, color = palette.mutedText) },
            leadingIcon = { DragonRadarIcon(size = 24.dp) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "清除")
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.cardSurface.copy(alpha = 0.86f),
                unfocusedContainerColor = palette.cardSurface.copy(alpha = 0.80f),
                focusedBorderColor = palette.radarGreen,
                unfocusedBorderColor = palette.inkBorder.copy(alpha = 0.65f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .focusRequester(searchFocusRequester)
        )

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (state.hasActiveRadarFilter) {
                item(key = "active_filter_bar") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val filterDesc = buildString {
                            state.radarStarFilter?.let {
                                val lvl = DragonImportanceLevel.fromStars(it)
                                append("${lvl.ballName}·${lvl.rankTitle} ")
                            }
                            state.radarTagFilter?.let { append("#$it ") }
                            state.radarMediaFilter?.let { append("文件柜：${it.label} ") }
                            if (state.searchQuery.isNotBlank()) append("关键词「${state.searchQuery}」")
                        }
                        Text(
                            text = "雷达锁定：$filterDesc",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.gokuOrange,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearAllFilters) {
                            Text("重置雷达", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                if (state.radarMediaFilter != null) {
                    val itemsList = state.radarMediaItems
                    if (itemsList.isEmpty()) {
                        item(key = "empty_media") {
                            MangaCard(modifier = Modifier.fillMaxWidth()) {
                                Text("文件柜里暂时还没有「${state.radarMediaFilter.label}」", color = palette.mutedText)
                            }
                        }
                    } else {
                        items(itemsList, key = { "${it.noteId}_${it.block.id}" }) { mediaItem ->
                            VaultMediaRowCard(
                                item = mediaItem,
                                onOpenNote = { onOpenNote(mediaItem.noteId) },
                                onOpenExternal = { onOpenExternalBlock(mediaItem.block) }
                            )
                        }
                    }
                } else {
                    val matched = state.radarFilteredNotes
                    if (matched.isEmpty()) {
                        item(key = "empty_notes") {
                            MangaCard(modifier = Modifier.fillMaxWidth()) {
                                Text("雷达扫描完毕：没有命中的胶囊笔记", color = palette.mutedText)
                            }
                        }
                    } else {
                        items(matched, key = { it.id }) { note ->
                            CleanCapsuleCard(
                                note = note,
                                onClick = { onOpenNote(note.id) },
                                onLongClick = { onOpenNote(note.id) }
                            )
                        }
                    }
                }
            } else {
                // 1. Seven Dragon Balls Importance Matrix
                item(key = "star_matrix") {
                    MangaCard(modifier = Modifier.fillMaxWidth()) {
                        Text("七龙珠重要度矩阵（点星珠直达）", fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DragonImportanceLevel.entries.reversed().forEach { level ->
                                val count = starCounts[level] ?: 0
                                val accent = level.accentColor()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = accent.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.8f)),
                                    modifier = Modifier.clickable { onSelectStar(level.stars) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        DragonBallBadge(stars = level.stars, size = 22.dp)
                                        Spacer(Modifier.width(6.dp))
                                        Column {
                                            Text(
                                                text = "${level.stars}星·${level.rankTitle}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "$count 颗胶囊",
                                                fontSize = 10.sp,
                                                color = palette.mutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Universal Multimodal File Vault (6 categories across all notes)
                item(key = "media_vault") {
                    MangaCard(modifier = Modifier.fillMaxWidth()) {
                        Text("万能胶囊文件柜（跨笔记全量直达）", fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Text("不用翻笔记，按类型直接找到所有图片/音视频/文档/网址", fontSize = 11.sp, color = palette.mutedText)
                        Spacer(Modifier.height(10.dp))

                        val cats = VaultMediaCategory.entries
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            cats.chunked(3).forEach { rowCats ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowCats.forEach { cat ->
                                        val (icon, color) = categoryVisual(cat)
                                        val count = mediaCounts[cat] ?: 0
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = color.copy(alpha = if (palette.isDark) 0.20f else 0.11f),
                                            border = BorderStroke(1.2.dp, color.copy(alpha = 0.75f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectMediaCategory(cat) }
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                            ) {
                                                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                                                Spacer(Modifier.height(4.dp))
                                                Text(cat.label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                                Text("$count 项", fontSize = 10.sp, color = palette.mutedText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Tag Cloud
                item(key = "tag_cloud") {
                    MangaCard(modifier = Modifier.fillMaxWidth()) {
                        Text("胶囊标签云", fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Spacer(Modifier.height(8.dp))
                        val tags = state.allTagsWithCount
                        if (tags.isEmpty()) {
                            Text("暂无标签，写闪念时输入 #标签 会自动归类到这里", fontSize = 12.sp, color = palette.mutedText)
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                tags.forEach { (tag, count) ->
                                    CapsulePill(
                                        label = "#$tag ($count)",
                                        accentColor = palette.gokuOrange,
                                        onClick = { onSelectTag(tag) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryVisual(cat: VaultMediaCategory): Pair<ImageVector, Color> {
    val palette = LocalDragonPalette.current
    return when (cat) {
        VaultMediaCategory.IMAGE -> Icons.Default.Image to palette.gokuOrange
        VaultMediaCategory.AUDIO -> Icons.Default.AudioFile to palette.radarGreen
        VaultMediaCategory.VIDEO -> Icons.Default.VideoFile to palette.starRed
        VaultMediaCategory.TEXT_FILE -> Icons.Default.Description to palette.kameBlue
        VaultMediaCategory.ATTACHMENT -> Icons.AutoMirrored.Filled.InsertDriveFile to palette.dragonGold
        VaultMediaCategory.WEB -> Icons.Default.Link to palette.capsuleCyan
    }
}

@Composable
private fun VaultMediaRowCard(
    item: VaultMediaItem,
    onOpenNote: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val palette = LocalDragonPalette.current
    MangaCard(onClick = onOpenNote, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if (item.block.type == BlockType.IMAGE) {
                AsyncImage(
                    model = toMediaUri(item.block.effectiveSource()),
                    contentDescription = item.block.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                DragonBallBadge(stars = item.noteStarCount, size = 34.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.block.displayName.ifBlank { item.block.uri.ifBlank { "未命名资源" } },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "所属胶囊：${item.noteTitle}",
                    fontSize = 11.sp,
                    color = palette.gokuOrange,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onOpenExternal) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "打开文件", tint = palette.kameBlue)
            }
        }
    }
}
