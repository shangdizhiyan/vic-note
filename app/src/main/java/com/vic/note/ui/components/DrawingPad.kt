package com.vic.note.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vic.note.model.DrawingPoint
import com.vic.note.model.DrawingStroke
import com.vic.note.ui.theme.LocalDragonPalette

private val PenColorOptions = listOf(
    0xFF141824L, // Comic Ink Black
    0xFFFF6B00L, // Goku Orange
    0xFF1D4ED8L, // Kame Blue
    0xFFD91E18L, // Dragon Star Red
    0xFF00A86BL, // Shenron Green
    0xFFEAB308L, // Super Saiyan Gold
    0xFF7C3AEDL, // Gohan Purple
    0xFFFFFFFFL  // Chalk White
)

@Composable
fun DrawingBlockCardBody(
    strokes: List<DrawingStroke>,
    onSaveStrokes: (List<DrawingStroke>) -> Unit
) {
    val palette = LocalDragonPalette.current
    var showFullPad by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (palette.isDark) Color(0xFF111827) else Color(0xFFFFFDF7))
                .border(1.2.dp, palette.inkBorder.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                .clickable { showFullPad = true }
        ) {
            if (strokes.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(Icons.Default.Brush, contentDescription = null, tint = palette.gokuOrange, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("点击打开手写涂鸦画板", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.mutedText)
                }
            } else {
                DrawingPreviewCanvas(strokes = strokes, modifier = Modifier.fillMaxSize())
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = palette.gokuOrange.copy(alpha = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = if (strokes.isEmpty()) "开始涂鸦" else "继续手绘 (${strokes.size}笔)",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (showFullPad) {
        FullscreenDrawingDialog(
            initialStrokes = strokes,
            onSave = { updated ->
                onSaveStrokes(updated)
                showFullPad = false
            },
            onDismiss = { showFullPad = false }
        )
    }
}

@Composable
fun DrawingPreviewCanvas(
    strokes: List<DrawingStroke>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val path = Path()
            stroke.points.forEachIndexed { idx, pt ->
                val px = pt.x * w
                val py = pt.y * h
                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            if (stroke.points.size == 1) {
                val p = stroke.points.first()
                drawCircle(
                    color = Color(stroke.colorHex),
                    radius = stroke.width * 0.6f,
                    center = Offset(p.x * w, p.y * h)
                )
            } else {
                drawPath(
                    path = path,
                    color = Color(stroke.colorHex),
                    style = Stroke(
                        width = stroke.width,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空当前涂鸦画板？", fontWeight = FontWeight.Black) },
            text = { Text("将清除全部 ${committedStrokes.size} 笔手绘内容（清空前未点保存可直接退出放弃）。") },
            confirmButton = {
                TextButton(onClick = {
                    committedStrokes.clear()
                    redoStrokes.clear()
                    showClearConfirm = false
                }) { Text("确认清空", color = palette.starRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消") }
            }
        )
    }
}

@Composable
fun FullscreenDrawingDialog(
    initialStrokes: List<DrawingStroke>,
    onSave: (List<DrawingStroke>) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDragonPalette.current
    val committedStrokes = remember { mutableStateListOf<DrawingStroke>().apply { addAll(initialStrokes) } }
    val redoStrokes = remember { mutableStateListOf<DrawingStroke>() }
    val activePoints = remember { mutableStateListOf<DrawingPoint>() }
    var selectedColorHex by remember { mutableStateOf(PenColorOptions[0]) }
    var strokeWidth by remember { mutableFloatStateOf(7f) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (palette.isDark) Color(0xFF0E1525) else Color(0xFFFFFDF7))
        ) {
            // Top Bar
            Surface(color = palette.kameBlue, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "取消", tint = Color.White)
                    }
                    Text(
                        text = "🎨 龙珠手写涂鸦画板",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = committedStrokes.isNotEmpty(),
                        onClick = {
                            if (committedStrokes.isNotEmpty()) {
                                val removed = committedStrokes.removeAt(committedStrokes.lastIndex)
                                redoStrokes.add(removed)
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "撤销",
                            tint = if (committedStrokes.isNotEmpty()) palette.dragonGold else Color.White.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        enabled = redoStrokes.isNotEmpty(),
                        onClick = {
                            if (redoStrokes.isNotEmpty()) {
                                val restored = redoStrokes.removeAt(redoStrokes.lastIndex)
                                committedStrokes.add(restored)
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "重做",
                            tint = if (redoStrokes.isNotEmpty()) palette.dragonGold else Color.White.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        enabled = committedStrokes.isNotEmpty(),
                        onClick = { showClearConfirm = true }
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = "清空",
                            tint = if (committedStrokes.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f)
                        )
                    }
                    TextButton(onClick = { onSave(committedStrokes.toList()) }) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = palette.radarGreen)
                        Spacer(Modifier.width(3.dp))
                        Text("保存", color = palette.radarGreen, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Drawing Canvas Area
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(selectedColorHex, strokeWidth, canvasSize) {
                        detectDragGestures(
                            onDragStart = { start ->
                                activePoints.clear()
                                val nx = (start.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (start.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                activePoints.add(DrawingPoint(nx, ny))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val pos = change.position
                                val nx = (pos.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (pos.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                activePoints.add(DrawingPoint(nx, ny))
                            },
                            onDragEnd = {
                                if (activePoints.isNotEmpty()) {
                                    committedStrokes.add(
                                        DrawingStroke(
                                            colorHex = selectedColorHex,
                                            width = strokeWidth,
                                            points = activePoints.toList()
                                        )
                                    )
                                    redoStrokes.clear()
                                    activePoints.clear()
                                }
                            }
                        )
                    }
            ) {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)

                fun renderStroke(stroke: DrawingStroke) {
                    if (stroke.points.isEmpty()) return
                    val path = Path()
                    stroke.points.forEachIndexed { idx, pt ->
                        val px = pt.x * w
                        val py = pt.y * h
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    if (stroke.points.size == 1) {
                        val p = stroke.points.first()
                        drawCircle(Color(stroke.colorHex), stroke.width * 0.6f, Offset(p.x * w, p.y * h))
                    } else {
                        drawPath(
                            path = path,
                            color = Color(stroke.colorHex),
                            style = Stroke(width = stroke.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                committedStrokes.forEach { renderStroke(it) }
                if (activePoints.isNotEmpty()) {
                    renderStroke(DrawingStroke(selectedColorHex, strokeWidth, activePoints.toList()))
                }
            }

            // Bottom Brush Controls
            Surface(
                color = palette.cardSurface,
                border = BorderStroke(1.5.dp, palette.inkBorder),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        PenColorOptions.forEach { hex ->
                            val selected = selectedColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.2.dp,
                                        color = if (selected) palette.gokuOrange else palette.inkBorder.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorHex = hex }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("笔尖粗细：", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        listOf("细" to 4f, "中" to 8f, "粗" to 15f).forEach { (label, wVal) ->
                            val selected = strokeWidth == wVal
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.gokuOrange else palette.paperBackground,
                                border = BorderStroke(1.2.dp, palette.inkBorder),
                                modifier = Modifier.clickable { strokeWidth = wVal }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else palette.mutedText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空当前涂鸦画板？", fontWeight = FontWeight.Black) },
            text = { Text("将清除全部 ${committedStrokes.size} 笔手绘内容（清空前未点保存可直接退出放弃）。") },
            confirmButton = {
                TextButton(onClick = {
                    committedStrokes.clear()
                    redoStrokes.clear()
                    showClearConfirm = false
                }) { Text("确认清空", color = palette.starRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消") }
            }
        )
    }
}
