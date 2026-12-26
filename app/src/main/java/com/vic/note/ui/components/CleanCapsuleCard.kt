package com.vic.note.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.DragonImportanceLevel
import com.vic.note.model.NotePaperColor
import com.vic.note.ui.theme.LocalDragonPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Easy Notes inspired sticky-card supporting both Masonry 2-column grid & List view,
 * individual pastel Dragon Ball paper colors, image cover preview, lock privacy & alarm badges.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CleanCapsuleCard(
    note: CapsuleNote,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isMasonry: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalDragonPalette.current
    val level = remember(note.starCount) { DragonImportanceLevel.fromStars(note.starCount) }
    val paperColor = remember(note.paperColorId) { NotePaperColor.fromId(note.paperColorId) }
    val shape = RoundedCornerShape(16.dp)
    val isShenronTier = note.starCount == 7

    val dateText = remember(note.updatedAt) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(note.updatedAt))
    }

    val coverImageSource = remember(note.blocks, note.locked) {
        if (note.locked) null
        else note.blocks.firstOrNull { it.type == BlockType.IMAGE }?.effectiveSource()?.takeIf { it.isNotBlank() }
    }

    val previewText = remember(note.blocks, note.locked) {
        if (note.locked) {
            "🔒 隐私加密胶囊，点击输入 4 位密码解锁查看"
        } else {
            note.blocks.firstOrNull {
                (it.type == BlockType.TEXT || it.type == BlockType.CALLOUT || it.type == BlockType.TOGGLE) && it.text.isNotBlank()
            }?.text?.replace("\n", " ")
                ?: note.blocks.firstOrNull { it.type == BlockType.CHECKLIST && it.checklistItems.isNotEmpty() }
                    ?.checklistItems?.joinToString(" · ") { (if (it.checked) "☑ " else "☐ ") + it.text }
                ?: note.blocks.firstOrNull { it.displayName.isNotBlank() }?.displayName
                ?: "空白胶囊，点击记录..."
        }
    }

    val mediaCount = remember(note.blocks) {
        note.blocks.count {
            it.type == BlockType.IMAGE ||
                it.type == BlockType.AUDIO ||
                it.type == BlockType.VIDEO ||
                it.type == BlockType.LOCAL_TEXT_FILE ||
                it.type == BlockType.LOCAL_FILE ||
                it.type == BlockType.WEB_RESOURCE ||
                it.type == BlockType.MINDMAP
        }
    }

    val hasDrawing = remember(note.blocks) { note.blocks.any { it.type == BlockType.DRAWING && it.drawingStrokes.isNotEmpty() } }
    val todoProgress = remember(note.blocks) {
        val all = note.blocks.filter { it.type == BlockType.CHECKLIST }.flatMap { it.checklistItems }
        if (all.isEmpty()) null else "${all.count { it.checked }}/${all.size}"
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.5.dp, y = 3.5.dp)
                .clip(shape)
                .background(
                    if (isShenronTier) palette.dragonGold.copy(alpha = 0.38f)
                    else palette.hardShadow.copy(alpha = if (palette.isDark) 0.50f else 0.16f)
                )
        )
        Surface(
            shape = shape,
            color = paperColor.cardColor(palette.isDark),
            border = BorderStroke(
                width = if (isShenronTier) 2.dp else 1.4.dp,
                color = if (isShenronTier) palette.dragonGold else palette.inkBorder.copy(alpha = 0.65f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Masonry cover image preview (Easy Notes signature visual polish)
                if (isMasonry && coverImageSource != null) {
                    AsyncImage(
                        model = toMediaUri(coverImageSource),
                        contentDescription = note.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                    )
                }

                Column(modifier = Modifier.padding(horizontal = if (isMasonry) 11.dp else 14.dp, vertical = 11.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DragonBallBadge(stars = note.starCount, size = if (isMasonry) 22.dp else 30.dp)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = note.title.ifBlank { "未命名胶囊" },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = if (isMasonry) 14.sp else 16.sp),
                            maxLines = if (isMasonry) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (note.locked) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.Lock, contentDescription = "已加密", tint = palette.starRed, modifier = Modifier.size(14.dp))
                        }
                        if (note.pinned) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.PushPin, contentDescription = "已置顶", tint = palette.gokuOrange, modifier = Modifier.size(14.dp))
                        }
                    }

                    Spacer(Modifier.height(5.dp))

                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (isMasonry) 12.5.sp else 13.5.sp,
                            lineHeight = if (isMasonry) 17.5.sp else 19.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (note.locked) 0.65f else 0.84f),
                        maxLines = if (isMasonry) 4 else 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(7.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isMasonry) "${level.stars}★·${note.category}" else "${level.ballName}·${level.rankTitle} · ${note.category}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = level.accentColor(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isMasonry) {
                            Text(dateText, fontSize = 10.5.sp, color = palette.mutedText)
                        }
                        if (note.reminderAtMillis != null) {
                            Icon(Icons.Default.Alarm, contentDescription = "已设提醒", tint = palette.gokuOrange, modifier = Modifier.size(12.dp))
                        }
                        if (hasDrawing) {
                            Icon(Icons.Default.Brush, contentDescription = "含涂鸦", tint = palette.capsuleCyan, modifier = Modifier.size(12.dp))
                        }
                        if (todoProgress != null && !note.locked) {
                            Text("☑$todoProgress", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.radarGreen)
                        }
                        if (mediaCount > 0 && !note.locked) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AttachFile, contentDescription = null, tint = palette.gokuOrange, modifier = Modifier.size(11.dp))
                                Text("$mediaCount", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.gokuOrange)
                            }
                        }
                    }
                    if (isMasonry) {
                        Spacer(Modifier.height(2.dp))
                        Text(dateText, fontSize = 10.sp, color = palette.mutedText)
                    }
                }
            }
        }
    }
}
