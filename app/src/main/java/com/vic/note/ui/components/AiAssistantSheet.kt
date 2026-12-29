package com.vic.note.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.data.AiQuickAction
import com.vic.note.data.DeepSeekAiLogic
import com.vic.note.data.DeepSeekConfig
import com.vic.note.data.DeepSeekPresetModel
import com.vic.note.data.DeepSeekReply
import com.vic.note.ui.theme.LocalDragonPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantSheet(
    config: DeepSeekConfig,
    noteImageCount: Int,
    includeImages: Boolean,
    isLoading: Boolean,
    latestReply: DeepSeekReply?,
    errorMessage: String?,
    onToggleIncludeImages: (Boolean) -> Unit,
    onSaveConfig: (DeepSeekConfig) -> Unit,
    onTestConnection: (DeepSeekConfig) -> Unit,
    onRunPrompt: (String) -> Unit,
    onInsertAsText: (String) -> Unit,
    onInsertAsCallout: (String) -> Unit,
    onInsertAsMindMap: (String) -> Unit,
    onInsertAsChecklist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDragonPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var showQuickConfig by remember(config.isConfigured) { mutableStateOf(!config.isConfigured) }
    var promptInput by remember { mutableStateOf("") }
    var showReasoning by remember(latestReply) { mutableStateOf(false) }

    // Inline quick config fields
    var apiKeyDraft by remember(config.apiKey) { mutableStateOf(config.apiKey) }
    var baseUrlDraft by remember(config.baseUrl) { mutableStateOf(config.baseUrl) }
    var modelDraft by remember(config.model) { mutableStateOf(config.model) }
    var showKeyPlain by remember { mutableStateOf(false) }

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
                .padding(horizontal = 18.dp, vertical = 4.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = palette.gokuOrange,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DeepSeek AI 写作副驾",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = if (config.isConfigured) {
                            "${config.model} · Key ${DeepSeekAiLogic.maskApiKey(config.apiKey)}"
                        } else {
                            "尚未配置 API Key（仅存本机私有存储，绝不上传）"
                        },
                        fontSize = 11.sp,
                        color = palette.mutedText
                    )
                }
                IconButton(onClick = { showQuickConfig = !showQuickConfig }) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "API 设置",
                        tint = if (showQuickConfig) palette.gokuOrange else palette.mutedText
                    )
                }
            }

            if (isLoading) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    color = palette.gokuOrange,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (noteImageCount > 0 && includeImages) {
                        "DeepSeek-Flash 正在阅读文字并分析 $noteImageCount 张图片/涂鸦..."
                    } else {
                        "DeepSeek 正在阅读当前笔记并思考中..."
                    },
                    fontSize = 11.5.sp,
                    color = palette.gokuOrange,
                    fontWeight = FontWeight.Medium
                )
            }

            // Inline Quick Config Panel
            if (showQuickConfig) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.paperBackground,
                    border = BorderStroke(0.7.dp, palette.inkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("DeepSeek API 快速配置", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = { apiKeyDraft = it },
                            singleLine = true,
                            label = { Text("DeepSeek API Key", fontSize = 12.sp) },
                            placeholder = { Text("sk-...", fontSize = 12.sp) },
                            visualTransformation = if (showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKeyPlain = !showKeyPlain }) {
                                    Icon(
                                        if (showKeyPlain) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "显示/隐藏"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DeepSeekPresetModel.entries.forEach { preset ->
                                val selected = modelDraft == preset.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.gokuOrange else palette.cardSurface,
                                    border = BorderStroke(0.7.dp, if (selected) palette.gokuOrange else palette.inkBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { modelDraft = preset.id }
                                ) {
                                    Text(
                                        text = "${preset.label} · ${preset.subtitle}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = baseUrlDraft,
                            onValueChange = { baseUrlDraft = it },
                            singleLine = true,
                            label = { Text("Base URL（默认官方接口）", fontSize = 12.sp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                enabled = !isLoading && apiKeyDraft.isNotBlank(),
                                onClick = {
                                    val draft = config.copy(
                                        apiKey = apiKeyDraft.trim(),
                                        baseUrl = baseUrlDraft.trim().ifBlank { "https://api.deepseek.com" },
                                        model = modelDraft.trim().ifBlank { "deepseek-flash" }
                                    )
                                    onSaveConfig(draft)
                                    onTestConnection(draft)
                                }
                            ) {
                                Text("测试连通", fontWeight = FontWeight.Medium)
                            }
                            TextButton(
                                onClick = {
                                    val draft = config.copy(
                                        apiKey = apiKeyDraft.trim(),
                                        baseUrl = baseUrlDraft.trim().ifBlank { "https://api.deepseek.com" },
                                        model = modelDraft.trim().ifBlank { "deepseek-flash" }
                                    )
                                    onSaveConfig(draft)
                                    if (draft.isConfigured) showQuickConfig = false
                                }
                            ) {
                                Text("保存配置", color = palette.gokuOrange, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Multimodal Vision Image Attachment Toggle Pill
            if (noteImageCount > 0) {
                val activeCount = minOf(noteImageCount, 6)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (includeImages) palette.gokuOrange.copy(alpha = 0.12f) else palette.paperBackground,
                    border = BorderStroke(
                        0.7.dp,
                        if (includeImages) palette.gokuOrange.copy(alpha = 0.55f) else palette.inkBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleIncludeImages(!includeImages) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            tint = if (includeImages) palette.gokuOrange else palette.mutedText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (includeImages) {
                                "已开启看图分析 · 附带本笔记 $activeCount 张图片/涂鸦（点此切换纯文字）"
                            } else {
                                "已暂停附带图片（本笔记含 $noteImageCount 张图，点此开启看图）"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (includeImages) palette.gokuOrange else palette.mutedText
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Quick Actions
            Text("一键智能处理当前笔记", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.mutedText)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AiQuickAction.entries.forEach { action ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.paperBackground,
                        border = BorderStroke(0.7.dp, palette.inkBorder),
                        modifier = Modifier.clickable(enabled = !isLoading) {
                            if (!config.isConfigured) {
                                showQuickConfig = true
                            } else {
                                onRunPrompt(action.promptInstruction)
                            }
                        }
                    ) {
                        Text(
                            text = action.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Free Prompt Box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("针对当前笔记自由提问或输入改写要求...", fontSize = 13.sp, color = palette.mutedText) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.gokuOrange,
                        unfocusedBorderColor = palette.inkBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (promptInput.isNotBlank() && !isLoading) palette.gokuOrange else palette.mutedText.copy(alpha = 0.22f),
                    modifier = Modifier
                        .size(50.dp)
                        .clickable(enabled = promptInput.isNotBlank() && !isLoading) {
                            if (!config.isConfigured) {
                                showQuickConfig = true
                            } else {
                                onRunPrompt(promptInput.trim())
                                promptInput = ""
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "发送", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.starRed.copy(alpha = 0.10f),
                    border = BorderStroke(0.7.dp, palette.starRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        fontSize = 12.sp,
                        color = palette.starRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Reply Display & 1-Tap Insert Bar
            if (latestReply != null) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.6.dp, color = palette.inkBorder)
                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val imgBadge = if (latestReply.attachedImageCount > 0) " · 看图 ${latestReply.attachedImageCount} 张" else ""
                    Text(
                        text = "DeepSeek 回复 · ${latestReply.modelUsed}$imgBadge (${latestReply.elapsedMs}ms)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.mutedText,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(latestReply.content))
                        Toast.makeText(context, "已复制 AI 回复", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("复制", fontSize = 12.sp)
                    }
                }

                if (latestReply.reasoningContent.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.paperBackground,
                        border = BorderStroke(0.6.dp, palette.inkBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showReasoning = !showReasoning }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "深度思考过程（DeepSeek-R1）",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.mutedText,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    if (showReasoning) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (showReasoning) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = latestReply.reasoningContent,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = palette.mutedText
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.paperBackground,
                    border = BorderStroke(0.7.dp, palette.inkBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    Box(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                        Text(
                            text = latestReply.content,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("一键写入当前笔记：", fontSize = 11.5.sp, color = palette.mutedText)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AiInsertButton(Icons.Default.TextFields, "插入正文块", palette.kameBlue) {
                        onInsertAsText(latestReply.content)
                        onDismiss()
                    }
                    AiInsertButton(Icons.Default.Bolt, "插入高亮块", palette.gokuOrange) {
                        onInsertAsCallout(latestReply.content)
                        onDismiss()
                    }
                    AiInsertButton(Icons.Default.AccountTree, "转思维导图", palette.capsuleCyan) {
                        onInsertAsMindMap(latestReply.content)
                        onDismiss()
                    }
                    AiInsertButton(Icons.Default.CheckBox, "转待办清单", palette.radarGreen) {
                        onInsertAsChecklist(latestReply.content)
                        onDismiss()
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AiInsertButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalDragonPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = if (palette.isDark) 0.18f else 0.10f),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
