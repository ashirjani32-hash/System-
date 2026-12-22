package com.example.apps

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalWinGlass
import com.example.vm.DesktopViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min

private enum class PaintTool { BRUSH, ERASER, LINE, RECT, CIRCLE }

private data class DrawStroke(
    val tool: PaintTool,
    val color: Color,
    val strokeWidth: Float,
    val points: List<Offset>
)

@Composable
fun PaintStudioApp(vm: DesktopViewModel) {
    val glass = LocalWinGlass.current
    val scope = rememberCoroutineScope()

    val strokes = remember { mutableStateListOf<DrawStroke>() }
    val redoStack = remember { mutableStateListOf<DrawStroke>() }
    var activeStroke by remember { mutableStateOf<DrawStroke?>(null) }
    var selectedTool by remember { mutableStateOf(PaintTool.BRUSH) }
    var selectedColor by remember { mutableStateOf(Color(0xFF0067C0)) }
    var brushSize by remember { mutableFloatStateOf(8f) }
    var canvasSize by remember { mutableStateOf(IntSize(800, 400)) }

    val palette = remember {
        listOf(
            Color(0xFF0F172A), Color(0xFFEF4444), Color(0xFFF59E0B),
            Color(0xFF22C55E), Color(0xFF0067C0), Color(0xFFA855F7)
        )
    }

    fun exportPng() {
        val w = canvasSize.width.coerceAtLeast(300)
        val h = canvasSize.height.coerceAtLeast(200)
        val snapshot = strokes.toList()
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = AndroidCanvas(bmp)
                c.drawColor(android.graphics.Color.WHITE)
                val p = AndroidPaint().apply {
                    isAntiAlias = true
                    style = AndroidPaint.Style.STROKE
                    strokeCap = AndroidPaint.Cap.ROUND
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                snapshot.forEach { st ->
                    p.color = if (st.tool == PaintTool.ERASER) android.graphics.Color.WHITE else st.color.toArgb()
                    p.strokeWidth = st.strokeWidth
                    when (st.tool) {
                        PaintTool.BRUSH, PaintTool.ERASER -> {
                            val path = AndroidPath()
                            st.points.firstOrNull()?.let { path.moveTo(it.x, it.y) }
                            st.points.drop(1).forEach { path.lineTo(it.x, it.y) }
                            c.drawPath(path, p)
                        }
                        PaintTool.LINE -> if (st.points.size >= 2) {
                            val a = st.points.first(); val b = st.points.last()
                            c.drawLine(a.x, a.y, b.x, b.y, p)
                        }
                        PaintTool.RECT -> if (st.points.size >= 2) {
                            val a = st.points.first(); val b = st.points.last()
                            c.drawRect(min(a.x, b.x), min(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y), p)
                        }
                        PaintTool.CIRCLE -> if (st.points.size >= 2) {
                            val a = st.points.first(); val b = st.points.last()
                            c.drawOval(min(a.x, b.x), min(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y), p)
                        }
                    }
                }
                val saved = vm.fs.saveBitmapToPictures(bmp, "Paint")
                bmp.recycle()
                saved
            }
            res.onSuccess {
                vm.bumpFsVersion()
                vm.showToast("Saved $it")
            }.onFailure {
                vm.showToast("Export failed: ${it.message}")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.cardBg)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolBtn(Icons.Rounded.Brush, selectedTool == PaintTool.BRUSH, "Brush") { selectedTool = PaintTool.BRUSH }
            ToolBtn(Icons.Rounded.CleaningServices, selectedTool == PaintTool.ERASER, "Eraser") { selectedTool = PaintTool.ERASER }
            ToolBtn(Icons.Rounded.HorizontalRule, selectedTool == PaintTool.LINE, "Line") { selectedTool = PaintTool.LINE }
            ToolBtn(Icons.Rounded.Rectangle, selectedTool == PaintTool.RECT, "Rectangle") { selectedTool = PaintTool.RECT }
            ToolBtn(Icons.Rounded.Circle, selectedTool == PaintTool.CIRCLE, "Circle") { selectedTool = PaintTool.CIRCLE }
            Spacer(Modifier.width(4.dp))
            palette.forEach { color ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(if (selectedColor == color) 2.dp else 1.dp, if (selectedColor == color) Color.White else Color.Gray, CircleShape)
                        .clickable { selectedColor = color }
                )
            }
            Spacer(Modifier.width(6.dp))
            Slider(value = brushSize, onValueChange = { brushSize = it }, valueRange = 2f..28f, modifier = Modifier.width(72.dp))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { if (strokes.isNotEmpty()) redoStack.add(strokes.removeAt(strokes.lastIndex)) }) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { if (redoStack.isNotEmpty()) strokes.add(redoStack.removeAt(redoStack.lastIndex)) }) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { strokes.clear(); redoStack.clear() }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Clear canvas", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { exportPng() }, modifier = Modifier.testTag("paint_save_png")) {
                Icon(Icons.Rounded.Save, contentDescription = "Save PNG", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = glass.divider)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .onSizeChanged { canvasSize = it }
                .pointerInput(selectedTool, selectedColor, brushSize) {
                    detectDragGestures(
                        onDragStart = { start ->
                            activeStroke = DrawStroke(selectedTool, selectedColor, brushSize, listOf(start))
                            redoStack.clear()
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            activeStroke = activeStroke?.let { st ->
                                if (st.tool == PaintTool.BRUSH || st.tool == PaintTool.ERASER) {
                                    st.copy(points = st.points + change.position)
                                } else {
                                    st.copy(points = listOf(st.points.first(), change.position))
                                }
                            }
                        },
                        onDragEnd = {
                            activeStroke?.let { strokes.add(it) }
                            activeStroke = null
                        },
                        onDragCancel = { activeStroke = null }
                    )
                }
        ) {
            val drawOne: (DrawStroke) -> Unit = { st ->
                val c = if (st.tool == PaintTool.ERASER) Color.White else st.color
                val strokeStyle = Stroke(width = st.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                when (st.tool) {
                    PaintTool.BRUSH, PaintTool.ERASER -> {
                        if (st.points.isNotEmpty()) {
                            val p = Path().apply {
                                moveTo(st.points.first().x, st.points.first().y)
                                st.points.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(p, color = c, style = strokeStyle)
                        }
                    }
                    PaintTool.LINE -> if (st.points.size >= 2) {
                        drawLine(c, st.points.first(), st.points.last(), strokeWidth = st.strokeWidth, cap = StrokeCap.Round)
                    }
                    PaintTool.RECT -> if (st.points.size >= 2) {
                        val a = st.points.first(); val b = st.points.last()
                        drawRect(c, Offset(min(a.x, b.x), min(a.y, b.y)), Size(abs(b.x - a.x), abs(b.y - a.y)), style = strokeStyle)
                    }
                    PaintTool.CIRCLE -> if (st.points.size >= 2) {
                        val a = st.points.first(); val b = st.points.last()
                        drawOval(c, Offset(min(a.x, b.x), min(a.y, b.y)), Size(abs(b.x - a.x), abs(b.y - a.y)), style = strokeStyle)
                    }
                }
            }
            strokes.forEach(drawOne)
            activeStroke?.let(drawOne)
        }
    }
}

@Composable
private fun ToolBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    desc: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Icon(
            icon,
            contentDescription = desc,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
