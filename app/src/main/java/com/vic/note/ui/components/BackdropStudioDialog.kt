package com.vic.note.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vic.note.data.BackdropConfig
import com.vic.note.ui.theme.LocalDragonPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackdropStudioDialog(
    config: BackdropConfig,
    activeFighter: DragonFighterTheme,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleAutoRotate: (Boolean) -> Unit,
    onSelectLockedFighter: (DragonFighterTheme?) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onCycleNow: () -> Unit,
    onImportWallpapers: (List<Uri>) -> Unit,
    onRemoveCustomWallpaper: (String) -> Unit
) {
    val palette = LocalDragonPalette.current

    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportWallpapers(uris)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DragonBallBadge(stars = 4, size = 26.dp)
                Spacer(Modifier.width(8.dp))
                Text("龙珠人物背景工坊", fontWeight = FontWeight.Black)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("启用龙珠人物背景", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            text = "当前：${if (config.customWallpaperPaths.isNotEmpty()) "相册自定义图包 (${config.customWallpaperPaths.size}张)" else "${activeFighter.displayName} · ${activeFighter.titleTag}"}",
                            fontSize = 11.sp,
                            color = palette.mutedText
                        )
                    }
                    Switch(checked = config.enabled, onCheckedChange = onToggleEnabled)
                }

                if (config.enabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("切换任意界面自动换人物", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("打开笔记、返回首页、切星级都会切换不同角色", fontSize = 11.sp, color = palette.mutedText)
                        }
                        Switch(checked = config.autoRotateOnScreenChange, onCheckedChange = onToggleAutoRotate)
                    }

                    // Opacity slider
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "背景显影浓度：${(config.opacity * 100).toInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onCycleNow) {
                                Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("立刻换一位", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Slider(
                            value = config.opacity,
                            onValueChange = onOpacityChange,
                            valueRange = 0.08f..0.85f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.gokuOrange,
                                activeTrackColor = palette.gokuOrange
                            )
                        )
                    }

                    // Built-in 7 HD Dragon Ball character thumbnails selector
                    Text("内置 7 张高清龙珠人物壁纸（点选锁定 / 再次点取消）：", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DragonFighterTheme.entries.forEach { fighter ->
                            val locked = config.lockedFighterName == fighter.name && !config.autoRotateOnScreenChange
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (locked) fighter.primaryAura.copy(alpha = 0.24f) else Color.Transparent)
                                    .clickable {
                                        onSelectLockedFighter(if (locked) null else fighter)
                                    }
                                    .padding(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        if (locked) 2.2.dp else 1.dp,
                                        if (locked) fighter.primaryAura else palette.inkBorder.copy(alpha = 0.4f)
                                    )
                                ) {
                                    AsyncImage(
                                        model = fighter.drawableRes,
                                        contentDescription = fighter.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(width = 58.dp, height = 78.dp)
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = fighter.displayName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (locked) fighter.primaryAura else if (palette.isDark) Color.White else palette.inkBorder
                                )
                            }
                        }
                    }

                    // Custom local Dragon Ball wallpaper pack importer
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "自定义相册龙珠人物图包（仅存本机，可多选）：",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "导入你相册里的高清悟空/贝吉塔/神龙壁纸后，每次切换界面就会自动轮换你的高清大图！",
                        fontSize = 11.sp,
                        color = palette.mutedText
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.gokuOrange.copy(alpha = 0.14f),
                        border = BorderStroke(1.3.dp, palette.gokuOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickImagesLauncher.launch(arrayOf("image/*")) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = palette.gokuOrange)
                            Spacer(Modifier.width(6.dp))
                            Text("从手机相册导入龙珠人物图（支持多选）", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.gokuOrange)
                        }
                    }

                    if (config.customWallpaperPaths.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            config.customWallpaperPaths.forEach { path ->
                                Box(modifier = Modifier.size(64.dp)) {
                                    AsyncImage(
                                        model = toMediaUri(path),
                                        contentDescription = "自定义壁纸",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    IconButton(
                                        onClick = { onRemoveCustomWallpaper(path) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.7f))
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "移除", tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成", fontWeight = FontWeight.ExtraBold, color = palette.gokuOrange)
            }
        }
    )
}
