package com.vic.note.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.model.CapsuleNote
import com.vic.note.ui.theme.LocalDragonPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrashBinDialog(
    trashedNotes: List<CapsuleNote>,
    onRestore: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDragonPalette.current
    val fmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    var confirmEmpty by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = palette.starRed)
                Spacer(Modifier.width(8.dp))
                Text("胶囊回收站 (${trashedNotes.size})", fontWeight = FontWeight.Black)
            }
        },
        text = {
            if (trashedNotes.isEmpty()) {
                Text(
                    text = "回收站空空如也。移入回收站的笔记可随时无损恢复，彻底销毁才会释放磁盘空间。",
                    fontSize = 13.sp,
                    color = palette.mutedText
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "点击绿色按钮一键还原，点击红色按钮彻底删除：",
                        fontSize = 11.5.sp,
                        color = palette.mutedText
                    )
                    trashedNotes.forEach { note ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.paperBackground,
                            border = BorderStroke(1.2.dp, palette.inkBorder.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                DragonBallBadge(stars = note.starCount, size = 24.dp)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title.ifBlank { "未命名胶囊" },
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val timeStr = note.trashedAtMillis?.let { fmt.format(Date(it)) } ?: ""
                                    Text(
                                        text = "删除于 $timeStr · ${note.category}",
                                        fontSize = 10.5.sp,
                                        color = palette.mutedText
                                    )
                                }
                                IconButton(
                                    onClick = { onRestore(note.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.RestoreFromTrash,
                                        contentDescription = "恢复笔记",
                                        tint = palette.radarGreen
                                    )
                                }
                                IconButton(
                                    onClick = { onDeletePermanently(note.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteForever,
                                        contentDescription = "彻底销毁",
                                        tint = palette.starRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                if (trashedNotes.isNotEmpty()) {
                    TextButton(onClick = { confirmEmpty = true }) {
                        Text("清空回收站", color = palette.starRed, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("关闭", fontWeight = FontWeight.Bold)
                }
            }
        }
    )

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text("彻底清空回收站？", fontWeight = FontWeight.Black) },
            text = { Text("将永久销毁全部 ${trashedNotes.size} 篇已删除胶囊及其托管附件，无法找回。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmEmpty = false
                    onEmptyTrash()
                }) { Text("确认清空", color = palette.starRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) { Text("取消") }
            }
        )
    }
}
