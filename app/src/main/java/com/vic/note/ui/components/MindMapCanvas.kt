package com.vic.note.ui.components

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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vic.note.data.MindMapEngine
import com.vic.note.model.MindMapNode
import com.vic.note.ui.theme.LocalDragonPalette

private val DragonBranchPalette = listOf(
    Color(0xFFFF6B00), // Goku Orange (Root)
    Color(0xFF1D4ED8), // Kame / Vegeta Blue
    Color(0xFF00A86B), // Piccolo / Radar Green
    Color(0xFFEAB308), // Super Saiyan Gold
    Color(0xFF7C3AED), // Gohan / Trunks Purple
    Color(0xFF0096C7), // Bulma Capsule Cyan
    Color(0xFFD91E18)  // Dragon Ball Star Red
)

@Composable
fun MindMapBlockCardBody(
    root: MindMapNode,
    onUpdateRoot: (MindMapNode) -> Unit
) {
    val palette = LocalDragonPalette.current
    var showFullscreen by remember { mutableStateOf(false) }
    var showOutlineEditor by remember { mutableStateOf(false) }
    val nodeCount = remember(root) { MindMapEngine.countNodes(root) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (palette.isDark) Color(0xFF0B1222) else Color(0xFFF9F4E8))
        ) {
            MindMapInteractiveCanvas(
                root = root,
                selectedNodeId = null,
                onSelectNode = { showFullscreen = true },
                initialScale = 0.62f,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.kameBlue.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clickable { showFullscreen = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Default.Fullscreen, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("全屏编辑 ($nodeCount 节点)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { showFullscreen = true }) {
                Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("可视化编辑脑图", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { showOutlineEditor = true }) {
                Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("大纲文本互转", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showFullscreen) {
        FullscreenMindMapDialog(
            root = root,
            onUpdateRoot = onUpdateRoot,
            onDismiss = { showFullscreen = false }
        )
    }

    if (showOutlineEditor) {
        MindMapOutlineDialog(
            root = root,
            onApply = { updated ->
                onUpdateRoot(updated)
                showOutlineEditor = false
            },
            onDismiss = { showOutlineEditor = false }
        )
    }
}

@Composable
fun FullscreenMindMapDialog(
    root: MindMapNode,
    onUpdateRoot: (MindMapNode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDragonPalette.current
    var selectedNodeId by remember(root.id) { mutableStateOf(root.id) }
    var resetCounter by remember { mutableStateOf(0) }
    var showAddChildDialog by remember { mutableStateOf(false) }
    var showEditLabelDialog by remember { mutableStateOf(false) }
    var showOutlineDialog by remember { mutableStateOf(false) }

    val layout = remember(root) { MindMapEngine.computeLayout(root) }
    val selectedNode = remember(layout, selectedNodeId) {
        layout.nodes.firstOrNull { it.node.id == selectedNodeId }?.node ?: root
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (palette.isDark) Color(0xFF0A101F) else Color(0xFFFFF8EE))
        ) {
            // Top bar
            Surface(
                color = palette.kameBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.AccountTree, contentDescription = null, tint = palette.dragonGold)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "思维导图工作台 · ${root.label}",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "单指拖动画布 · 双指缩放 · 点节点编辑",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = { resetCounter++ }) {
                        Icon(Icons.Default.CenterFocusStrong, contentDescription = "重置视野", tint = palette.dragonGold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White)
                    }
                }
            }

            // Interactive Canvas
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                MindMapInteractiveCanvas(
                    root = root,
                    selectedNodeId = selectedNode.id,
                    onSelectNode = { selectedNodeId = it },
                    initialScale = 0.85f,
                    resetKey = resetCounter,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Bottom Node Editing Bar
            Surface(
                color = palette.cardSurface,
                border = BorderStroke(1.5.dp, palette.inkBorder),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "当前选中节点：「${selectedNode.label}」",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.gokuOrange,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        MindMapToolChip(Icons.Default.Add, "+ 子节点", palette.gokuOrange) {
                            showAddChildDialog = true
                        }
                        MindMapToolChip(Icons.Default.Edit, "改文字", palette.kameBlue) {
                            showEditLabelDialog = true
                        }
                        MindMapToolChip(Icons.Default.Palette, "换龙珠色", palette.dragonGold) {
                            onUpdateRoot(MindMapEngine.cycleColor(root, selectedNode.id))
                        }
                        if (selectedNode.children.isNotEmpty()) {
                            MindMapToolChip(
                                if (selectedNode.collapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                                if (selectedNode.collapsed) "展开分支" else "折叠分支",
                                palette.radarGreen
                            ) {
                                onUpdateRoot(MindMapEngine.toggleCollapse(root, selectedNode.id))
                            }
                        }
                        MindMapToolChip(Icons.Default.TextFields, "大纲互转", palette.capsuleCyan) {
                            showOutlineDialog = true
                        }
                        if (selectedNode.id != root.id) {
                            MindMapToolChip(Icons.Default.DeleteOutline, "删分支", palette.starRed) {
                                onUpdateRoot(MindMapEngine.deleteNode(root, selectedNode.id))
                                selectedNodeId = root.id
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
            title = { Text("在「${selectedNode.label}」下添加子节点", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    placeholder = { Text("输入分支内容...") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (input.isNotBlank()) {
                        onUpdateRoot(MindMapEngine.addChild(root, selectedNode.id, input))
                    }
                    showAddChildDialog = false
                }) { Text("添加", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddChildDialog = false }) { Text("取消") }
            }
        )
    }

    if (showEditLabelDialog) {
        var input by remember(selectedNode.id) { mutableStateOf(selectedNode.label) }
        AlertDialog(
            onDismissRequest = { showEditLabelDialog = false },
            title = { Text("编辑节点文字", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateRoot(MindMapEngine.updateLabel(root, selectedNode.id, input))
                    showEditLabelDialog = false
                }) { Text("保存", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditLabelDialog = false }) { Text("取消") }
            }
        )
    }

    if (showOutlineDialog) {
        MindMapOutlineDialog(
            root = root,
            onApply = { updated ->
                onUpdateRoot(updated)
                selectedNodeId = updated.id
                showOutlineDialog = false
            },
            onDismiss = { showOutlineDialog = false }
        )
    }
}

@Composable
private fun MindMapOutlineDialog(
    root: MindMapNode,
    onApply: (MindMapNode) -> Unit,
    onDismiss: () -> Unit
) {
    var outline by remember(root) { mutableStateOf(MindMapEngine.toOutlineText(root)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Markdown 大纲 ↔ 思维导图", fontWeight = FontWeight.Black) },
        text = {
            Column {
                Text(
                    text = "用 # 表示中心主题，用缩进 + `- ` 表示多级分支，点击生成即可同步刷新脑图：",
                    fontSize = 11.5.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = outline,
                    onValueChange = { outline = it },
                    minLines = 8,
                    maxLines = 14,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onApply(MindMapEngine.fromOutlineText(root.label, outline))
            }) { Text("同步到脑图", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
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
        color = accent.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
        border = BorderStroke(1.2.dp, accent),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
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
fun MindMapInteractiveCanvas(
    root: MindMapNode,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit,
    initialScale: Float = 0.8f,
    resetKey: Int = 0,
    modifier: Modifier = Modifier
) {
    val palette = LocalDragonPalette.current
    val layout = remember(root) { MindMapEngine.computeLayout(root) }
    val textMeasurer = rememberTextMeasurer()

    var scale by remember(resetKey) { mutableFloatStateOf(initialScale) }
    var pan by remember(resetKey) { mutableStateOf(Offset(20f, 30f)) }

    Canvas(
        modifier = modifier
            .pointerInput(layout) {
                detectTransformGestures { _, panDelta, zoomDelta, _ ->
                    scale = (scale * zoomDelta).coerceIn(0.32f, 2.4f)
                    pan += panDelta
                }
            }
            .pointerInput(layout, scale, pan) {
                detectTapGestures { tap ->
                    val logicalX = (tap.x - pan.x) / scale
                    val logicalY = (tap.y - pan.y) / scale
                    val hit = layout.nodes.firstOrNull { n ->
                        logicalX in n.x..(n.x + n.width) &&
                            logicalY in (n.y - n.height / 2f)..(n.y + n.height / 2f)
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
            // 1. Draw smooth Dragon-Ball colored cubic Bezier curves
            layout.nodes.forEach { item ->
                val parent = item.parentId?.let { byId[it] } ?: return@forEach
                val startX = parent.x + parent.width
                val startY = parent.y
                val endX = item.x
                val endY = item.y
                val midX = (startX + endX) / 2f
                val branchColor = DragonBranchPalette[item.node.colorIndex % DragonBranchPalette.size]

                val curve = Path().apply {
                    moveTo(startX, startY)
                    cubicTo(midX, startY, midX, endY, endX, endY)
                }
                drawPath(curve, color = branchColor, style = Stroke(width = 3.5f))
            }

            // 2. Draw crisp comic-styled nodes + centered labels
            layout.nodes.forEach { item ->
                val accent = DragonBranchPalette[item.node.colorIndex % DragonBranchPalette.size]
                val isSelected = item.node.id == selectedNodeId
                val topLeft = Offset(item.x, item.y - item.height / 2f)
                val rectSize = Size(item.width, item.height)

                // Soft comic shadow
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.18f),
                    topLeft = Offset(topLeft.x + 3f, topLeft.y + 4f),
                    size = rectSize,
                    cornerRadius = CornerRadius(14f, 14f)
                )

                val fill = when {
                    item.depth == 0 -> accent
                    palette.isDark -> Color(0xFF1A243B)
                    else -> Color.White
                }
                drawRoundRect(
                    color = fill,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = if (isSelected) Color(0xFFFFD60A) else accent,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = if (isSelected) 4.5f else 2.2f)
                )

                val labelColor = when {
                    item.depth == 0 -> Color.White
                    palette.isDark -> Color(0xFFF1F5F9)
                    else -> Color(0xFF141824)
                }
                val suffix = if (item.node.collapsed && item.node.children.isNotEmpty()) {
                    " (+${item.node.children.size})"
                } else ""
                val textResult = textMeasurer.measure(
                    text = item.node.label + suffix,
                    style = TextStyle(
                        color = labelColor,
                        fontSize = if (item.depth == 0) 15.sp else 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = (item.width - 24f).toInt().coerceAtLeast(30))
                )
                drawText(
                    textLayoutResult = textResult,
                    topLeft = Offset(
                        x = topLeft.x + (item.width - textResult.size.width) / 2f,
                        y = topLeft.y + (item.height - textResult.size.height) / 2f
                    )
                )
            }
        }
    }
}
