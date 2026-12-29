package com.vic.note.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiSymbols
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vic.note.data.MindMapEngine
import com.vic.note.data.MindMapExporter
import com.vic.note.data.MindMapLayoutType
import com.vic.note.data.MindMapMarkerPresets
import com.vic.note.data.MindMapTheme
import com.vic.note.model.MindMapNode
import com.vic.note.ui.theme.LocalDragonPalette
import kotlinx.coroutines.launch

/**
 * Inline XMind preview card inside NoteEditorScreen with auto Fit-to-Screen framing,
 * 1-tap fullscreen workbench, outline switcher & ultra-HD PNG export.
 */
@Composable
fun MindMapBlockCardBody(
    root: MindMapNode,
    onUpdateRoot: (MindMapNode) -> Unit
) {
    val palette = LocalDragonPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showFullscreen by remember { mutableStateOf(false) }
    var openFullscreenInOutline by remember { mutableStateOf(false) }
    val nodeCount = remember(root) { MindMapEngine.countNodes(root) }
    val theme = remember(root.themeId) { MindMapTheme.fromId(root.themeId) }
    val layoutType = remember(root.layoutType) { MindMapLayoutType.fromName(root.layoutType) }
    val canvasBg = Color(if (palette.isDark) theme.canvasDarkHex else theme.canvasLightHex)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(225.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(canvasBg)
        ) {
            MindMapInteractiveCanvas(
                root = root,
                selectedNodeId = null,
                onSelectNode = {
                    openFullscreenInOutline = false
                    showFullscreen = true
                },
                onToggleCollapseNode = { id -> onUpdateRoot(MindMapEngine.toggleCollapse(root, id)) },
                resetKey = nodeCount,
                autoFitOnLayoutChange = true,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.90f else 0.92f),
                border = BorderStroke(0.7.dp, palette.inkBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clickable {
                        openFullscreenInOutline = false
                        showFullscreen = true
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Default.Fullscreen, contentDescription = null, tint = palette.gokuOrange, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${layoutType.shortLabel} · $nodeCount 节点",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            TextButton(onClick = {
                openFullscreenInOutline = false
                showFullscreen = true
            }) {
                Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("XMind 全屏编辑", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            TextButton(onClick = {
                openFullscreenInOutline = true
                showFullscreen = true
            }) {
                Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("大纲极速改", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            TextButton(onClick = {
                scope.launch {
                    MindMapExporter.exportMindMapPngAndShare(context, root, darkMode = palette.isDark)
                        .onFailure { err ->
                            Toast.makeText(context, "导出失败：${err.localizedMessage ?: ""}", Toast.LENGTH_SHORT).show()
                        }
                }
            }) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("导出高清图", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    if (showFullscreen) {
        FullscreenMindMapDialog(
            root = root,
            startInOutlineMode = openFullscreenInOutline,
            onUpdateRoot = onUpdateRoot,
            onDismiss = { showFullscreen = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullscreenMindMapDialog(
    root: MindMapNode,
    startInOutlineMode: Boolean = false,
    onUpdateRoot: (MindMapNode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDragonPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedNodeId by remember(root.id) { mutableStateOf(root.id) }
    var isOutlineMode by remember { mutableStateOf(startInOutlineMode) }
    var outlineDraft by remember(root) { mutableStateOf(MindMapEngine.toOutlineText(root)) }
    var fitCounter by remember { mutableIntStateOf(0) }

    var showAddChildDialog by remember { mutableStateOf(false) }
    var showAddSiblingDialog by remember { mutableStateOf(false) }
    var showEditLabelDialog by remember { mutableStateOf(false) }
    var showMarkerDialog by remember { mutableStateOf(false) }
    var showLayoutPicker by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }

    val layout = remember(root) { MindMapEngine.computeLayout(root) }
    val selectedNode = remember(layout, selectedNodeId) {
        layout.nodes.firstOrNull { it.node.id == selectedNodeId }?.node ?: root
    }
    val theme = remember(root.themeId) { MindMapTheme.fromId(root.themeId) }
    val layoutType = remember(root.layoutType) { MindMapLayoutType.fromName(root.layoutType) }
    val canvasBg = Color(if (palette.isDark) theme.canvasDarkHex else theme.canvasLightHex)

    fun commitOutlineIfNeeded() {
        val currentText = MindMapEngine.toOutlineText(root)
        if (outlineDraft.trim() != currentText.trim()) {
            val parsed = MindMapEngine.fromOutlineText(
                fallbackTitle = root.label,
                rawText = outlineDraft,
                preserveLayout = root.layoutType,
                preserveTheme = root.themeId
            )
            onUpdateRoot(parsed)
            selectedNodeId = parsed.id
        }
    }

    Dialog(
        onDismissRequest = {
            if (isOutlineMode) commitOutlineIfNeeded()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBg)
        ) {
            // Minimalist Paper Top Bar with Map ⇄ Outline Segmented Toggle
            Surface(
                color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.96f else 0.98f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        IconButton(onClick = {
                            if (isOutlineMode) commitOutlineIfNeeded()
                            onDismiss()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "关闭")
                        }

                        // Phone-friendly Map | Outline Dual-Mode Switcher
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.paperBackground,
                            border = BorderStroke(0.7.dp, palette.inkBorder)
                        ) {
                            Row(modifier = Modifier.padding(3.dp)) {
                                SegmentedModeTab("导图", !isOutlineMode) {
                                    if (isOutlineMode) {
                                        commitOutlineIfNeeded()
                                        isOutlineMode = false
                                        fitCounter++
                                    }
                                }
                                SegmentedModeTab("大纲", isOutlineMode) {
                                    if (!isOutlineMode) {
                                        outlineDraft = MindMapEngine.toOutlineText(root)
                                        isOutlineMode = true
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        if (!isOutlineMode) {
                            IconButton(onClick = { fitCounter++ }) {
                                Icon(
                                    Icons.Default.CenterFocusStrong,
                                    contentDescription = "居中适配屏幕",
                                    tint = palette.gokuOrange
                                )
                            }
                        }
                        IconButton(onClick = {
                            if (isOutlineMode) commitOutlineIfNeeded()
                            scope.launch {
                                MindMapExporter.exportMindMapPngAndShare(context, root, darkMode = palette.isDark)
                                    .onSuccess {
                                        Toast.makeText(context, "已生成 2.4x 超清思维导图 PNG", Toast.LENGTH_SHORT).show()
                                    }
                                    .onFailure { err ->
                                        Toast.makeText(context, "导出失败：${err.localizedMessage ?: ""}", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        }) {
                            Icon(Icons.Default.Image, contentDescription = "导出超清图片")
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = palette.inkBorder)
                }
            }

            // Main Area: Either XMind Interactive Canvas or Fast Mobile Outline Editor
            if (isOutlineMode) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "手机极速大纲模式：用 # 写中心主题，每级缩进 2 个空格 + `- ` 写分支，切回「导图」即刻生成 XMind 图形",
                        fontSize = 11.5.sp,
                        color = palette.mutedText
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = outlineDraft,
                        onValueChange = { outlineDraft = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 23.sp),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.cardSurface,
                            unfocusedContainerColor = palette.cardSurface,
                            focusedBorderColor = palette.gokuOrange,
                            unfocusedBorderColor = palette.inkBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.gokuOrange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .clickable {
                                commitOutlineIfNeeded()
                                isOutlineMode = false
                                fitCounter++
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                            Text("同步并查看 XMind 导图", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    MindMapInteractiveCanvas(
                        root = root,
                        selectedNodeId = selectedNode.id,
                        onSelectNode = { selectedNodeId = it },
                        onToggleCollapseNode = { id -> onUpdateRoot(MindMapEngine.toggleCollapse(root, id)) },
                        resetKey = fitCounter,
                        autoFitOnLayoutChange = true,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle floating pill showing current layout & theme
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.cardSurface.copy(alpha = 0.86f),
                        border = BorderStroke(0.6.dp, palette.inkBorder),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clickable { showLayoutPicker = true }
                    ) {
                        Text(
                            text = "${layoutType.shortLabel} · ${theme.label}",
                            fontSize = 11.sp,
                            color = palette.mutedText,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Bottom One-Hand Thumb Editing Dock
                Surface(
                    color = palette.cardSurface.copy(alpha = if (palette.isDark) 0.96f else 0.98f),
                    border = BorderStroke(0.6.dp, palette.inkBorder),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "已选：${if (selectedNode.badge.isNotBlank()) "${selectedNode.badge} " else ""}${selectedNode.label}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.gokuOrange,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "双指缩放 · 单指拖动",
                                fontSize = 10.5.sp,
                                color = palette.mutedText
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            MindMapToolChip(Icons.Default.SubdirectoryArrowRight, "+ 子节点", palette.gokuOrange) {
                                showAddChildDialog = true
                            }
                            MindMapToolChip(Icons.Default.Add, "+ 同级", palette.radarGreen) {
                                showAddSiblingDialog = true
                            }
                            MindMapToolChip(Icons.Default.Edit, "改字", palette.kameBlue) {
                                showEditLabelDialog = true
                            }
                            MindMapToolChip(Icons.Default.EmojiSymbols, "标记", palette.dragonGold) {
                                showMarkerDialog = true
                            }
                            MindMapToolChip(Icons.Default.ViewQuilt, "结构", palette.capsuleCyan) {
                                showLayoutPicker = true
                            }
                            MindMapToolChip(Icons.Default.Palette, "主题", palette.gokuOrange) {
                                showThemePicker = true
                            }
                            if (selectedNode.children.isNotEmpty()) {
                                MindMapToolChip(
                                    if (selectedNode.collapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                                    if (selectedNode.collapsed) "展开" else "收起",
                                    palette.radarGreen
                                ) {
                                    onUpdateRoot(MindMapEngine.toggleCollapse(root, selectedNode.id))
                                }
                            }
                            if (selectedNode.id != root.id) {
                                MindMapToolChip(Icons.Default.ArrowUpward, "上移", palette.mutedText) {
                                    onUpdateRoot(MindMapEngine.moveNodeOrder(root, selectedNode.id, -1))
                                }
                                MindMapToolChip(Icons.Default.ArrowDownward, "下移", palette.mutedText) {
                                    onUpdateRoot(MindMapEngine.moveNodeOrder(root, selectedNode.id, +1))
                                }
                                MindMapToolChip(Icons.Default.DeleteOutline, "删除", palette.starRed) {
                                    onUpdateRoot(MindMapEngine.deleteNode(root, selectedNode.id))
                                    selectedNodeId = root.id
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddChildDialog) {
        var input by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddChildDialog = false },
            title = { Text("在「${selectedNode.label}」下添加子节点", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("输入分支内容（长文字自动换行）...") },
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (input.isNotBlank()) {
                        onUpdateRoot(MindMapEngine.addChild(root, selectedNode.id, input))
                    }
                    showAddChildDialog = false
                }) { Text("添加", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddChildDialog = false }) { Text("取消") }
            }
        )
    }

    if (showAddSiblingDialog) {
        var input by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSiblingDialog = false },
            title = { Text("添加同级兄弟节点", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("输入同级节点内容...") },
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (input.isNotBlank()) {
                        val (updated, newId) = MindMapEngine.addSibling(root, selectedNode.id, input)
                        onUpdateRoot(updated)
                        selectedNodeId = newId
                    }
                    showAddSiblingDialog = false
                }) { Text("添加", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSiblingDialog = false }) { Text("取消") }
            }
        )
    }

    if (showEditLabelDialog) {
        var input by remember(selectedNode.id) { mutableStateOf(selectedNode.label) }
        AlertDialog(
            onDismissRequest = { showEditLabelDialog = false },
            title = { Text("编辑节点文字", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateRoot(MindMapEngine.updateLabel(root, selectedNode.id, input))
                    showEditLabelDialog = false
                }) { Text("保存", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditLabelDialog = false }) { Text("取消") }
            }
        )
    }

    if (showMarkerDialog) {
        AlertDialog(
            onDismissRequest = { showMarkerDialog = false },
            title = { Text("给节点添加 XMind 标记", fontWeight = FontWeight.Bold) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MindMapMarkerPresets.forEach { (badge, title) ->
                        val selected = selectedNode.badge == badge
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.gokuOrange.copy(alpha = 0.18f) else palette.paperBackground,
                            border = BorderStroke(0.8.dp, if (selected) palette.gokuOrange else palette.inkBorder),
                            modifier = Modifier.clickable {
                                onUpdateRoot(MindMapEngine.setBadge(root, selectedNode.id, badge))
                                showMarkerDialog = false
                            }
                        ) {
                            Text(
                                text = if (badge.isBlank()) title else "$badge $title",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMarkerDialog = false }) { Text("关闭") }
            }
        )
    }

    if (showLayoutPicker) {
        AlertDialog(
            onDismissRequest = { showLayoutPicker = false },
            title = { Text("切换 XMind 导图结构", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MindMapLayoutType.entries.forEach { option ->
                        val selected = layoutType == option
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.gokuOrange.copy(alpha = 0.14f) else palette.paperBackground,
                            border = BorderStroke(0.8.dp, if (selected) palette.gokuOrange else palette.inkBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateRoot(MindMapEngine.setLayoutType(root, option))
                                    fitCounter++
                                    showLayoutPicker = false
                                }
                        ) {
                            Text(
                                text = option.label + if (selected) " ✓" else "",
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) palette.gokuOrange else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLayoutPicker = false }) { Text("关闭") }
            }
        )
    }

    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            title = { Text("切换 XMind 主题与分支配色", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MindMapTheme.entries.forEach { option ->
                        val selected = theme == option
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.gokuOrange.copy(alpha = 0.14f) else palette.paperBackground,
                            border = BorderStroke(0.8.dp, if (selected) palette.gokuOrange else palette.inkBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateRoot(MindMapEngine.setTheme(root, option))
                                    showThemePicker = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = option.label + if (selected) " ✓" else "",
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    option.branchColorsHex.take(4).forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(hex))
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (selectedNode.id != root.id) {
                        TextButton(onClick = {
                            onUpdateRoot(MindMapEngine.cycleColor(root, selectedNode.id))
                            showThemePicker = false
                        }) {
                            Text("仅切换当前分支颜色", color = palette.gokuOrange)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemePicker = false }) { Text("关闭") }
            }
        )
    }
}

@Composable
private fun SegmentedModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalDragonPalette.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.surface else palette.mutedText,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun MindMapToolChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalDragonPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.paperBackground,
        border = BorderStroke(0.7.dp, palette.inkBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun MindMapInteractiveCanvas(
    root: MindMapNode,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit,
    onToggleCollapseNode: ((String) -> Unit)? = null,
    resetKey: Int = 0,
    autoFitOnLayoutChange: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalDragonPalette.current
    val layout = remember(root) { MindMapEngine.computeLayout(root) }
    val theme = remember(root.themeId) { MindMapTheme.fromId(root.themeId) }
    val branchColors = remember(theme) { theme.branchColorsHex.map { Color(it) } }
    val textMeasurer = rememberTextMeasurer()

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(0.85f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var hasInitializedFit by remember { mutableStateOf(false) }

    fun fitToViewport(size: IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        val pad = 24f
        val availW = (size.width - pad * 2).coerceAtLeast(1f)
        val availH = (size.height - pad * 2).coerceAtLeast(1f)
        val fitScale = minOf(
            availW / layout.totalWidth.coerceAtLeast(1f),
            availH / layout.totalHeight.coerceAtLeast(1f),
            1.15f
        ).coerceIn(0.30f, 1.35f)
        scale = fitScale
        pan = Offset(
            x = (size.width - layout.totalWidth * fitScale) / 2f,
            y = (size.height - layout.totalHeight * fitScale) / 2f
        )
    }

    LaunchedEffect(canvasSize, resetKey, if (autoFitOnLayoutChange) root.layoutType else "") {
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            if (!hasInitializedFit || resetKey > 0 || autoFitOnLayoutChange) {
                fitToViewport(canvasSize)
                hasInitializedFit = true
            }
        }
    }

    Canvas(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .pointerInput(layout) {
                detectTransformGestures { _, panDelta, zoomDelta, _ ->
                    scale = (scale * zoomDelta).coerceIn(0.26f, 2.8f)
                    pan += panDelta
                }
            }
            .pointerInput(layout, scale, pan) {
                detectTapGestures { tap ->
                    val logicalX = (tap.x - pan.x) / scale
                    val logicalY = (tap.y - pan.y) / scale

                    // 1. Check collapse badge dot tap first (generous 22px touch radius)
                    if (onToggleCollapseNode != null) {
                        val dotHit = layout.nodes.firstOrNull { n ->
                            if (n.node.children.isEmpty()) return@firstOrNull false
                            val dx = when {
                                layout.layoutType == MindMapLayoutType.ORG_DOWN -> n.x + n.width / 2f
                                n.side < 0 -> n.x - 12f
                                else -> n.x + n.width + 12f
                            }
                            val dy = if (layout.layoutType == MindMapLayoutType.ORG_DOWN) n.y + n.height / 2f + 12f else n.y
                            val distSq = (logicalX - dx) * (logicalX - dx) + (logicalY - dy) * (logicalY - dy)
                            distSq <= 22f * 22f
                        }
                        if (dotHit != null) {
                            onToggleCollapseNode(dotHit.node.id)
                            return@detectTapGestures
                        }
                    }

                    // 2. Finger-friendly padded node hit test (+14px tolerance around node bounds)
                    val hitPad = 14f
                    val hit = layout.nodes.firstOrNull { n ->
                        logicalX in (n.x - hitPad)..(n.x + n.width + hitPad) &&
                            logicalY in (n.y - n.height / 2f - hitPad)..(n.y + n.height / 2f + hitPad)
                    }
                    if (hit != null) {
                        onSelectNode(hit.node.id)
                    }
                }
            }
    ) {
        val byId = layout.nodes.associateBy { it.node.id }

        withTransform({
            translate(pan.x, pan.y)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            // 1. XMind Organic Tapered Curves & Orthogonal Org Connectors
            layout.nodes.forEach { item ->
                val parent = item.parentId?.let { byId[it] } ?: return@forEach
                val accent = branchColors[Math.floorMod(item.node.colorIndex, branchColors.size)]
                val strokeW = when (item.depth) {
                    1 -> 4.2f
                    2 -> 2.4f
                    else -> 1.8f
                }

                if (layout.layoutType == MindMapLayoutType.ORG_DOWN) {
                    val sx = parent.x + parent.width / 2f
                    val sy = parent.y + parent.height / 2f
                    val ex = item.x + item.width / 2f
                    val ey = item.y - item.height / 2f
                    val midY = (sy + ey) / 2f
                    val path = Path().apply {
                        moveTo(sx, sy)
                        lineTo(sx, midY)
                        lineTo(ex, midY)
                        lineTo(ex, ey)
                    }
                    drawPath(
                        path = path,
                        color = accent,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                } else {
                    val isLeft = item.side < 0
                    val sx = when {
                        parent.depth == 0 && isLeft -> parent.x + 8f
                        parent.depth == 0 -> parent.x + parent.width - 8f
                        isLeft -> parent.x
                        else -> parent.x + parent.width
                    }
                    val sy = if (parent.depth >= 2) parent.y + parent.height / 2f - 4f else parent.y
                    val ex = if (isLeft) item.x + item.width else item.x
                    val ey = if (item.depth >= 2) item.y + item.height / 2f - 4f else item.y
                    val midX = (sx + ex) / 2f

                    val curve = Path().apply {
                        moveTo(sx, sy)
                        cubicTo(midX, sy, midX, ey, ex, ey)
                    }
                    drawPath(
                        path = curve,
                        color = accent,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 2. 3-Tier XMind Nodes: Central Pill / Primary Card / Secondary Underline
            layout.nodes.forEach { item ->
                val accent = branchColors[Math.floorMod(item.node.colorIndex, branchColors.size)]
                val isSelected = item.node.id == selectedNodeId
                val topLeft = Offset(item.x, item.y - item.height / 2f)
                val rectSize = Size(item.width, item.height)

                when {
                    item.depth == 0 -> {
                        // Central Topic Pill
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.14f),
                            topLeft = Offset(topLeft.x, topLeft.y + 4f),
                            size = rectSize,
                            cornerRadius = CornerRadius(18f, 18f)
                        )
                        drawRoundRect(
                            color = Color(theme.rootFillHex),
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = CornerRadius(18f, 18f)
                        )
                        if (isSelected) {
                            drawRoundRect(
                                color = palette.gokuOrange,
                                topLeft = Offset(topLeft.x - 3f, topLeft.y - 3f),
                                size = Size(rectSize.width + 6f, rectSize.height + 6f),
                                cornerRadius = CornerRadius(20f, 20f),
                                style = Stroke(width = 3f)
                            )
                        }
                    }

                    item.depth == 1 || layout.layoutType == MindMapLayoutType.ORG_DOWN -> {
                        // Primary Branch Card
                        drawRoundRect(
                            color = Color.Black.copy(alpha = if (palette.isDark) 0.22f else 0.08f),
                            topLeft = Offset(topLeft.x, topLeft.y + 2.5f),
                            size = rectSize,
                            cornerRadius = CornerRadius(13f, 13f)
                        )
                        val fill = if (palette.isDark) Color(0xFF1D222D) else Color.White
                        drawRoundRect(
                            color = fill,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = CornerRadius(13f, 13f)
                        )
                        drawRoundRect(
                            color = if (isSelected) palette.gokuOrange else accent,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = CornerRadius(13f, 13f),
                            style = Stroke(width = if (isSelected) 3.4f else 2.0f)
                        )
                    }

                    else -> {
                        // XMind Signature Underline-Style Sub-node (ultra-clean on small screens)
                        if (isSelected) {
                            drawRoundRect(
                                color = accent.copy(alpha = if (palette.isDark) 0.24f else 0.13f),
                                topLeft = topLeft,
                                size = rectSize,
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                        val lineY = topLeft.y + item.height - 4f
                        drawLine(
                            color = if (isSelected) palette.gokuOrange else accent,
                            start = Offset(topLeft.x, lineY),
                            end = Offset(topLeft.x + item.width, lineY),
                            strokeWidth = if (isSelected) 3.0f else 2.0f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Multi-line crisp text rendering
                val labelColor = when {
                    item.depth == 0 -> Color.White
                    palette.isDark -> Color(0xFFF3F4F6)
                    else -> Color(0xFF1C1917)
                }
                val fontSizeSp = when (item.depth) {
                    0 -> 15.5.sp
                    1 -> 13.5.sp
                    else -> 12.5.sp
                }
                val fontWeight = when (item.depth) {
                    0 -> FontWeight.Bold
                    1 -> FontWeight.SemiBold
                    else -> FontWeight.Normal
                }
                val joinedText = item.lines.joinToString("\n")
                val measured = textMeasurer.measure(
                    text = joinedText,
                    style = TextStyle(
                        color = labelColor,
                        fontSize = fontSizeSp,
                        fontWeight = fontWeight,
                        lineHeight = fontSizeSp * 1.32f
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = (item.width - 14f).toInt().coerceAtLeast(36))
                )
                val textX = when {
                    item.depth <= 1 || layout.layoutType == MindMapLayoutType.ORG_DOWN ->
                        topLeft.x + (item.width - measured.size.width) / 2f
                    item.side < 0 -> topLeft.x + item.width - measured.size.width - 6f
                    else -> topLeft.x + 6f
                }
                val verticalBias = if (item.depth >= 2 && layout.layoutType != MindMapLayoutType.ORG_DOWN) -3f else 0f
                val textY = topLeft.y + (item.height - measured.size.height) / 2f + verticalBias
                drawText(measured, topLeft = Offset(textX, textY))

                // Interactive Collapse Count Dot (XMind signature)
                if (item.node.children.isNotEmpty() && (item.node.collapsed || isSelected)) {
                    val dotX = when {
                        layout.layoutType == MindMapLayoutType.ORG_DOWN -> topLeft.x + item.width / 2f
                        item.side < 0 -> topLeft.x - 12f
                        else -> topLeft.x + item.width + 12f
                    }
                    val dotY = if (layout.layoutType == MindMapLayoutType.ORG_DOWN) {
                        topLeft.y + item.height + 12f
                    } else if (item.depth >= 2) {
                        topLeft.y + item.height - 4f
                    } else {
                        item.y
                    }
                    val dotRadius = 10f
                    drawCircle(
                        color = if (item.node.collapsed) accent else palette.cardSurface,
                        radius = dotRadius,
                        center = Offset(dotX, dotY)
                    )
                    drawCircle(
                        color = accent,
                        radius = dotRadius,
                        center = Offset(dotX, dotY),
                        style = Stroke(width = 1.6f)
                    )
                    val dotLabel = if (item.node.collapsed) "${MindMapEngine.countDescendants(item.node)}" else "−"
                    val dotText = textMeasurer.measure(
                        text = dotLabel,
                        style = TextStyle(
                            color = if (item.node.collapsed) Color.White else accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    drawText(
                        dotText,
                        topLeft = Offset(dotX - dotText.size.width / 2f, dotY - dotText.size.height / 2f)
                    )
                }
            }
        }
    }
}
