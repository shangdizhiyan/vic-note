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
import androidx.compose.material.icons.filled.AttachFile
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.model.BlockType
import com.vic.note.model.CapsuleNote
import com.vic.note.model.DragonImportanceLevel
import com.vic.note.ui.theme.LocalDragonPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clean, high-breathing-room capsule note card used across Home & Radar screens.
 * Short press opens the note; long press opens quick actions (Pin / Star / Export / Delete).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CleanCapsuleCard(
    note: CapsuleNote,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDragonPalette.current
    val level = remember(note.starCount) { DragonImportanceLevel.fromStars(note.starCount) }
    val shape = RoundedCornerShape(16.dp)
    val isShenronTier = note.starCount == 7

    val dateText = remember(note.updatedAt) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(note.updatedAt))
    }

    val previewText = remember(note.blocks) {
        note.blocks.firstOrNull {
            (it.type == BlockType.TEXT || it.type == BlockType.CALLOUT || it.type == BlockType.TOGGLE) && it.text.isNotBlank()
        }?.text?.replace("\n", " ")
            ?: note.blocks.firstOrNull { it.displayName.isNotBlank() }?.displayName
            ?: "空白胶囊，点击进入记录..."
    }

    val mediaCount = remember(note.blocks) {
        note.blocks.count {
            it.type == BlockType.IMAGE ||
                it.type == BlockType.AUDIO ||
                it.type == BlockType.VIDEO ||
                it.type == BlockType.LOCAL_TEXT_FILE ||
                it.type == BlockType.LOCAL_FILE ||
                it.type == BlockType.WEB_RESOURCE
        }
    }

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
                    if (isShenronTier) palette.dragonGold.copy(alpha = 0.35f)
                    else palette.hardShadow.copy(alpha = if (palette.isDark) 0.50f else 0.16f)
                )
        )
        Surface(
            shape = shape,
            color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.78f else 0.85f),
            border = BorderStroke(
                width = if (isShenronTier) 2.dp else 1.4.dp,
                color = if (isShenronTier) palette.dragonGold else palette.inkBorder.copy(alpha = 0.75f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                DragonBallBadge(stars = note.starCount, size = 32.dp)
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = note.title.ifBlank { "未命名胶囊" },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (note.pinned) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "已置顶",
                                tint = palette.gokuOrange,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(7.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${level.ballName}·${level.rankTitle}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = level.accentColor()
                        )
                        Text(
                            text = dateText,
                            fontSize = 11.sp,
                            color = palette.mutedText
                        )
                        if (todoProgress != null) {
                            Text(
                                text = "☑ $todoProgress",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.radarGreen
                            )
                        }
                        if (mediaCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = null,
                                    tint = palette.gokuOrange,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$mediaCount",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.gokuOrange
                                )
                            }
                        }
                        if (note.tags.isNotEmpty()) {
                            Text(
                                text = "#${note.tags.first()}",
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
    }
}
