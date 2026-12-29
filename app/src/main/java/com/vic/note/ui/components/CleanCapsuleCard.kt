package com.vic.note.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.vic.note.model.NotePaperColor
import com.vic.note.ui.theme.LocalDragonPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Minimalist Craft / Apple Notes fine-paper note card.
 * Generous breathing room, crisp typography hierarchy, restrained metadata footer, zero visual clutter.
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
    val paperColor = remember(note.paperColorId) { NotePaperColor.fromId(note.paperColorId) }
    val shape = RoundedCornerShape(18.dp)
    val isShenronTier = note.starCount == 7

    val dateText = remember(note.updatedAt) {
        SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(note.updatedAt))
    }

    val coverImageSource = remember(note.blocks, note.locked) {
        if (note.locked) null
        else note.blocks.firstOrNull { it.type == BlockType.IMAGE }?.effectiveSource()?.takeIf { it.isNotBlank() }
    }

    val previewText = remember(note.blocks, note.locked) {
        if (note.locked) {
            "隐私加密笔记，点击输入 4 位密码查看"
        } else {
            note.blocks.firstOrNull {
                (it.type == BlockType.TEXT || it.type == BlockType.CALLOUT || it.type == BlockType.TOGGLE) && it.text.isNotBlank()
            }?.text?.replace("\n", " ")
                ?: note.blocks.firstOrNull { it.type == BlockType.CHECKLIST && it.checklistItems.isNotEmpty() }
                    ?.checklistItems?.joinToString(" · ") { (if (it.checked) "☑ " else "☐ ") + it.text }
                ?: note.blocks.firstOrNull { it.displayName.isNotBlank() }?.displayName
                ?: "点击开始书写..."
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

    Surface(
        shape = shape,
        color = paperColor.cardColor(palette.isDark),
        shadowElevation = if (palette.isDark) 1.dp else 2.dp,
        border = BorderStroke(
            width = if (isShenronTier) 1.1.dp else 0.7.dp,
            color = if (isShenronTier) palette.dragonGold.copy(alpha = 0.65f) else palette.inkBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isMasonry && coverImageSource != null) {
                AsyncImage(
                    model = toMediaUri(coverImageSource),
                    contentDescription = note.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                )
            }

            Column(
                modifier = Modifier.padding(
                    horizontal = if (isMasonry) 13.dp else 16.dp,
                    vertical = if (isMasonry) 13.dp else 14.dp
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DragonBallBadge(stars = note.starCount, size = if (isMasonry) 18.dp else 22.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = note.title.ifBlank { "无标题笔记" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isMasonry) 14.5.sp else 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = if (isMasonry) 20.sp else 22.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (isMasonry) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (note.locked) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = "已加密",
                            tint = palette.mutedText,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (note.pinned) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = "已置顶",
                            tint = palette.gokuOrange,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (isMasonry) 13.sp else 14.sp,
                        lineHeight = if (isMasonry) 19.sp else 21.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (note.locked) 0.50f else 0.72f),
                    maxLines = if (isMasonry) 4 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isMasonry) note.category else "${note.category} · $dateText",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = !isMasonry)
                    )
                    if (isMasonry) {
                        Spacer(Modifier.weight(1f))
                    }
                    if (note.reminderAtMillis != null) {
                        Icon(Icons.Default.Alarm, contentDescription = "已设提醒", tint = palette.gokuOrange, modifier = Modifier.size(12.dp))
                    }
                    if (hasDrawing) {
                        Icon(Icons.Default.Brush, contentDescription = "含涂鸦", tint = palette.mutedText, modifier = Modifier.size(12.dp))
                    }
                    if (todoProgress != null && !note.locked) {
                        Text(todoProgress, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = palette.radarGreen)
                    }
                    if (mediaCount > 0 && !note.locked) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(11.dp))
                            Text("$mediaCount", fontSize = 10.5.sp, color = palette.mutedText)
                        }
                    }
                }
                if (isMasonry) {
                    Spacer(Modifier.height(2.dp))
                    Text(dateText, fontSize = 10.sp, color = palette.mutedText.copy(alpha = 0.78f))
                }
            }
        }
    }
}
