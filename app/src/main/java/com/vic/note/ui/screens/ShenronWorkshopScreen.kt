package com.vic.note.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vic.note.data.DeepSeekAiLogic
import com.vic.note.data.DeepSeekConfig
import com.vic.note.data.DeepSeekPresetModel
import com.vic.note.data.KnowledgeGraphEngine
import com.vic.note.data.MediaClassifier
import com.vic.note.data.MemoryProfile
import com.vic.note.data.StorageLimitTier
import com.vic.note.ui.VicNoteUiState
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.DragonFighterTheme
import com.vic.note.ui.components.MangaCard
import com.vic.note.ui.components.toMediaUri
import com.vic.note.ui.theme.LocalDragonPalette

/**
 * Tab 4: Shenron Personalization & Visual Workshop Screen.
 * Full HD Dragon Ball character wallpaper gallery, custom gallery importer, theme & vault stats.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShenronWorkshopScreen(
    state: VicNoteUiState,
    onToggleDarkTheme: () -> Unit,
    onToggleBackdropEnabled: (Boolean) -> Unit,
    onToggleAutoRotate: (Boolean) -> Unit,
    onSelectLockedFighter: (DragonFighterTheme?) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onCycleCharacterNow: () -> Unit,
    onImportWallpapers: (List<Uri>) -> Unit,
    onRemoveCustomWallpaper: (String) -> Unit,
    onSelectStorageLimit: (StorageLimitTier) -> Unit,
    onSelectMemoryProfile: (MemoryProfile) -> Unit,
    onClearTempCache: () -> Unit,
    suggestedBackupFileName: () -> String,
    onExportFullVault: (Uri) -> Unit,
    onRestoreFullVault: (Uri) -> Unit,
    onOpenTrashBin: () -> Unit,
    onRequestChangePin: () -> Unit,
    onSaveDeepSeekConfig: (DeepSeekConfig) -> Unit,
    onTestDeepSeekConnection: (DeepSeekConfig) -> Unit
) {
    val palette = LocalDragonPalette.current
    val config = state.backdropConfig
    val totalMedia = remember(state.notes) { KnowledgeGraphEngine.collectVaultMedia(state.activeNotes).size }

    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportWallpapers(uris)
    }

    val backupVaultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportFullVault(uri)
    }

    val restoreVaultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreFullVault(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            DragonBallBadge(stars = 7, size = 28.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("工坊与设置", fontWeight = FontWeight.Bold, fontSize = 23.sp)
                Text("极简纸感 · 氛围壁纸 · 本地数据主权", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = palette.mutedText)
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 0. DeepSeek AI Assistant Configuration Card
            item(key = "deepseek_ai_config") {
                val aiCfg = state.deepSeekConfig
                var apiKeyInput by remember(aiCfg.apiKey) { mutableStateOf(aiCfg.apiKey) }
                var baseUrlInput by remember(aiCfg.baseUrl) { mutableStateOf(aiCfg.baseUrl) }
                var modelInput by remember(aiCfg.model) { mutableStateOf(aiCfg.model) }
                var showPlainKey by remember { mutableStateOf(false) }

                MangaCard(borderColor = palette.gokuOrange, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.gokuOrange)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DeepSeek AI 助手配置", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(
                                text = if (aiCfg.isConfigured) {
                                    "已就绪 · ${aiCfg.model} · Key ${DeepSeekAiLogic.maskApiKey(aiCfg.apiKey)}"
                                } else {
                                    "配置后可在任意笔记右上角点 ✨ 进行文字与看图分析"
                                },
                                fontSize = 11.5.sp,
                                color = if (aiCfg.isConfigured) palette.radarGreen else palette.mutedText,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        singleLine = true,
                        label = { Text("DeepSeek API Key（仅存本机私有沙盒）", fontSize = 12.sp) },
                        placeholder = { Text("sk-...", fontSize = 12.sp) },
                        visualTransformation = if (showPlainKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPlainKey = !showPlainKey }) {
                                Icon(
                                    if (showPlainKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "显示/隐藏"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))
                    Text("选择模型：", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.mutedText)
                    Spacer(Modifier.height(6.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DeepSeekPresetModel.entries.forEach { preset ->
                            val selected = modelInput == preset.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) palette.gokuOrange.copy(alpha = 0.14f) else palette.paperBackground,
                                border = BorderStroke(
                                    if (selected) 1.1.dp else 0.7.dp,
                                    if (selected) palette.gokuOrange else palette.inkBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { modelInput = preset.id }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = preset.label + if (selected) " ✓" else "",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) palette.gokuOrange else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        fontSize = 10.5.sp,
                                        color = palette.mutedText
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = modelInput,
                        onValueChange = { modelInput = it },
                        singleLine = true,
                        label = { Text("模型名称（可自定义）", fontSize = 12.sp) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = baseUrlInput,
                        onValueChange = { baseUrlInput = it },
                        singleLine = true,
                        label = { Text("API Base URL（默认官方，支持中转兼容地址）", fontSize = 12.sp) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!state.aiTestStatus.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = state.aiTestStatus,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.aiTestStatus.startsWith("✅")) palette.radarGreen else palette.starRed
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.paperBackground,
                            border = BorderStroke(0.8.dp, palette.inkBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = !state.aiLoading) {
                                    val cfg = aiCfg.copy(
                                        apiKey = apiKeyInput.trim(),
                                        baseUrl = baseUrlInput.trim().ifBlank { "https://api.deepseek.com" },
                                        model = modelInput.trim().ifBlank { "deepseek-flash" }
                                    )
                                    onSaveDeepSeekConfig(cfg)
                                    onTestDeepSeekConnection(cfg)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (state.aiLoading) "检测中..." else "测试 API 连通",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.gokuOrange,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val cfg = aiCfg.copy(
                                        apiKey = apiKeyInput.trim(),
                                        baseUrl = baseUrlInput.trim().ifBlank { "https://api.deepseek.com" },
                                        model = modelInput.trim().ifBlank { "deepseek-flash" }
                                    )
                                    onSaveDeepSeekConfig(cfg)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = "保存 DeepSeek 配置",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 1. HD Dragon Ball Character Gallery
            item(key = "hd_gallery") {
                MangaCard(borderColor = palette.dragonGold, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("氛围背景壁纸（关闭即享纯纸感）", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(
                                text = if (config.enabled) "当前氛围：${state.activeFighter.displayName} · 显影 ${(config.opacity * 100).toInt()}%" else "当前为极简纯纸画布（零壁纸干扰）",
                                fontSize = 11.5.sp,
                                color = palette.mutedText,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Switch(checked = config.enabled, onCheckedChange = onToggleBackdropEnabled)
                    }

                    if (config.enabled) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            DragonFighterTheme.entries.forEach { fighter ->
                                val locked = config.lockedFighterName == fighter.name && !config.autoRotateOnScreenChange
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectLockedFighter(if (locked) null else fighter) }
                                        .padding(2.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            if (locked) 2.5.dp else 1.2.dp,
                                            if (locked) palette.dragonGold else palette.inkBorder.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        AsyncImage(
                                            model = fighter.drawableRes,
                                            contentDescription = fighter.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(width = 82.dp, height = 116.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (locked) "★ ${fighter.displayName}" else fighter.displayName,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (locked) palette.gokuOrange else palette.mutedText
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("切换任意界面自动换不同人物", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("点选上方人物可锁定；再次点击恢复自动轮换", fontSize = 11.sp, color = palette.mutedText)
                            }
                            Switch(checked = config.autoRotateOnScreenChange, onCheckedChange = onToggleAutoRotate)
                        }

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
                            TextButton(onClick = onCycleCharacterNow) {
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
                }
            }

            // 2. Custom Gallery Wallpaper Importer
            item(key = "custom_pack") {
                MangaCard(modifier = Modifier.fillMaxWidth()) {
                    Text("我的相册龙珠图包（仅存本机）", fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("导入手机相册里的任意龙珠壁纸后，切屏将自动轮换你的私藏大图", fontSize = 11.sp, color = palette.mutedText)
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.gokuOrange.copy(alpha = 0.16f),
                        border = BorderStroke(1.3.dp, palette.gokuOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickImagesLauncher.launch(arrayOf("image/*")) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 11.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = palette.gokuOrange)
                            Spacer(Modifier.width(6.dp))
                            Text("从相册导入高清壁纸（支持多选）", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = palette.gokuOrange)
                        }
                    }

                    if (config.customWallpaperPaths.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            config.customWallpaperPaths.forEach { path ->
                                Box(modifier = Modifier.size(68.dp)) {
                                    AsyncImage(
                                        model = toMediaUri(path),
                                        contentDescription = "自定义壁纸",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    IconButton(
                                        onClick = { onRemoveCustomWallpaper(path) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "移除", tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Storage Capacity & RAM Memory Control Center
            item(key = "storage_and_ram") {
                val m = state.storageMetrics
                val s = state.storageSettings
                MangaCard(borderColor = palette.radarGreen, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = palette.radarGreen)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("存储空间与运行内存控制中心", fontWeight = FontWeight.Black, fontSize = 15.sp)
                            Text(
                                text = "本地优先架构 · 默认无限存储（手机剩余 ${MediaClassifier.formatFileSize(m.deviceFreeBytes).ifBlank { "检测中" }}）",
                                fontSize = 11.sp,
                                color = palette.radarGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "本机已用：${MediaClassifier.formatFileSize(m.totalAppUsedBytes).ifBlank { "0 B" }}（笔记文本 ${MediaClassifier.formatFileSize(m.notesJsonBytes).ifBlank { "0 B" }} · 托管附件 ${MediaClassifier.formatFileSize(m.attachmentsBytes).ifBlank { "0 B" }} · 临时缓存 ${MediaClassifier.formatFileSize(m.tempCacheBytes).ifBlank { "0 B" }}）",
                        fontSize = 11.5.sp,
                        color = palette.mutedText
                    )

                    Spacer(Modifier.height(10.dp))
                    Text("胶囊存储上限策略：", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StorageLimitTier.entries.forEach { tier ->
                            val selected = s.limitTier == tier
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.radarGreen else palette.paperBackground.copy(alpha = 0.65f),
                                border = BorderStroke(1.2.dp, if (selected) palette.inkBorder else palette.radarGreen.copy(alpha = 0.6f)),
                                modifier = Modifier.clickable { onSelectStorageLimit(tier) }
                            ) {
                                Text(
                                    text = tier.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else palette.mutedText,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = palette.gokuOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("运行内存（RAM）图片缓存档位：", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MemoryProfile.entries.forEach { profile ->
                            val selected = s.memoryProfile == profile
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.gokuOrange.copy(alpha = 0.22f) else palette.paperBackground.copy(alpha = 0.55f),
                                border = BorderStroke(1.2.dp, if (selected) palette.gokuOrange else palette.inkBorder.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectMemoryProfile(profile) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.label + if (selected) " ✓" else "",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (selected) palette.gokuOrange else palette.mutedText
                                        )
                                        Text(profile.desc, fontSize = 11.sp, color = palette.mutedText)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.kameBlue.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, palette.kameBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onClearTempCache)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, tint = palette.kameBlue, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("一键清理临时缓存（绝不删正式笔记）", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.kameBlue)
                        }
                    }
                }
            }

            // 3.5 Full Vault Backup/Restore, Trash Bin & Privacy PIN Center
            item(key = "vault_backup_and_security") {
                val hasPin = !state.easyPrefs.pinHash.isNullOrBlank()
                val trashCount = state.trashedNotes.size
                MangaCard(borderColor = palette.kameBlue, modifier = Modifier.fillMaxWidth()) {
                    Text("🛡️ 整库备份、回收站与隐私安全", fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text(
                        text = "换手机/重装一键打包全部笔记+附件，智能合并无损恢复",
                        fontSize = 11.sp,
                        color = palette.mutedText
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.gokuOrange.copy(alpha = 0.16f),
                            border = BorderStroke(1.3.dp, palette.gokuOrange),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { backupVaultLauncher.launch(suggestedBackupFileName()) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                            ) {
                                Icon(Icons.Default.Backup, contentDescription = null, tint = palette.gokuOrange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("整库备份 ZIP", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.gokuOrange)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.radarGreen.copy(alpha = 0.15f),
                            border = BorderStroke(1.3.dp, palette.radarGreen),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { restoreVaultLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, tint = palette.radarGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("从备份恢复", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.radarGreen)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.starRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, palette.starRed.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenTrashBin)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = palette.starRed, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("回收站 ($trashCount)", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.starRed)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.kameBlue.copy(alpha = 0.13f),
                            border = BorderStroke(1.2.dp, palette.kameBlue.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onRequestChangePin)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = palette.kameBlue, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (hasPin) "修改 PIN 密码" else "设置 PIN 密码",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.kameBlue
                                )
                            }
                        }
                    }
                }
            }

            // 4. Appearance & Vault Data Ownership Card
            item(key = "theme_and_data") {
                MangaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (state.darkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = palette.dragonGold
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (state.darkTheme) "赛亚深空暗黑模式" else "悟道漫画暖纸模式", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            Text("切换日间/夜间护眼高对比配色（自动永久记住）", fontSize = 11.sp, color = palette.mutedText)
                        }
                        Switch(checked = state.darkTheme, onCheckedChange = { onToggleDarkTheme() })
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "胶囊库统计：${state.activeNotes.size} 篇正式笔记 · ${state.trashedNotes.size} 篇回收站 · $totalMedia 个多媒体/文件块 · 100% 本地主权",
                        fontSize = 11.5.sp,
                        color = palette.mutedText
                    )
                }
            }
        }
    }
}
