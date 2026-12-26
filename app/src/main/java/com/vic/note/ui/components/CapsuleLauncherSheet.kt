package com.vic.note.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.data.NoteTemplateType
import com.vic.note.ui.theme.LocalDragonPalette

/**
 * Hoi-Poi Capsule Launcher Sheet triggered by the global 4-Star Dragon Ball '+' button.
 * Combines Flomo instant thought capture + quick blank/daily/template/file creation in one crisp sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapsuleLauncherSheet(
    onDismiss: () -> Unit,
    onQuickCapture: (String) -> Unit,
    onCreateTemplate: (NoteTemplateType) -> Unit,
    onOpenTodayDaily: () -> Unit,
    onCreateWithLocalUri: (Uri) -> Unit
) {
    val palette = LocalDragonPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var flashInput by remember { mutableStateOf("") }

    val pickAnyFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onDismiss()
            onCreateWithLocalUri(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DragonBallBadge(stars = 4, size = 26.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "万能胶囊发射台",
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "HOI-POI CAPSULE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.gokuOrange
                )
            }

            Spacer(Modifier.height(12.dp))

            // 1. Instant Flomo Flash Thought / Quick URL Capture
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = flashInput,
                    onValueChange = { flashInput = it },
                    placeholder = {
                        Text(
                            text = "⚡ 闪电速记：写想法、#标签、[[双链]] 或贴网址...",
                            fontSize = 13.sp,
                            color = palette.mutedText
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.gokuOrange,
                        unfocusedBorderColor = palette.inkBorder.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (flashInput.isNotBlank()) palette.gokuOrange else palette.mutedText.copy(alpha = 0.25f),
                    border = BorderStroke(1.3.dp, palette.inkBorder),
                    modifier = Modifier
                        .size(52.dp)
                        .clickable(enabled = flashInput.isNotBlank()) {
                            onQuickCapture(flashInput)
                            flashInput = ""
                            onDismiss()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Bolt, contentDescription = "发射闪念", tint = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 2. Four Core Creation Tiles
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LauncherTile(
                    icon = Icons.AutoMirrored.Filled.NoteAdd,
                    label = "空白笔记",
                    accent = palette.kameBlue,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onCreateTemplate(NoteTemplateType.BLANK)
                    }
                )
                LauncherTile(
                    icon = Icons.Default.CalendarToday,
                    label = "今日修炼",
                    accent = palette.gokuOrange,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenTodayDaily()
                    }
                )
                LauncherTile(
                    icon = Icons.Default.AttachFile,
                    label = "装入文件",
                    accent = palette.radarGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { pickAnyFile.launch(arrayOf("*/*")) }
                )
                LauncherTile(
                    icon = Icons.Default.Link,
                    label = "速存网址",
                    accent = palette.capsuleCyan,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (flashInput.isBlank()) {
                            flashInput = "https://"
                        } else {
                            onQuickCapture(flashInput)
                            flashInput = ""
                            onDismiss()
                        }
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            // 3. Pro Templates Shortcut Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TemplateStripButton(
                    icon = Icons.Default.MenuBook,
                    title = "深度拆解模板",
                    subtitle = "六星 · 读书/视频/资料",
                    accent = palette.dragonGold,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onCreateTemplate(NoteTemplateType.STUDY)
                    }
                )
                TemplateStripButton(
                    icon = Icons.Default.RocketLaunch,
                    title = "项目作战室",
                    subtitle = "七星 · 神龙必达模板",
                    accent = palette.starRed,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onCreateTemplate(NoteTemplateType.PROJECT)
                    }
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun LauncherTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalDragonPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
        border = BorderStroke(1.3.dp, accent),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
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
private fun TemplateStripButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalDragonPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.paperBackground.copy(alpha = if (palette.isDark) 0.55f else 0.75f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, fontSize = 10.sp, color = palette.mutedText)
            }
        }
    }
}
