package com.example.pocketpaint

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas as NativeCanvas
import android.graphics.Paint as NativePaint
import android.graphics.Path as NativePath
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

private enum class Tool { PENCIL, ERASER, LINE, RECTANGLE, OVAL }

private data class Mark(
    val tool: Tool,
    val points: List<Offset>,
    val color: Color,
    val width: Float
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PocketPaintApp() }
    }
}

@Composable
private fun PocketPaintApp() {
    val context = LocalContext.current
    val marks = remember { mutableStateListOf<Mark>() }
    val redo = remember { mutableStateListOf<Mark>() }
    var selectedTool by remember { mutableStateOf(Tool.PENCIL) }
    var selectedColor by remember { mutableStateOf(Color.Black) }
    var strokeWidth by remember { mutableFloatStateOf(5f) }
    var activeMark by remember { mutableStateOf<Mark?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize(1200, 750)) }

    fun undo() {
        if (marks.isNotEmpty()) redo.add(marks.removeAt(marks.lastIndex))
    }
    fun redoAction() {
        if (redo.isNotEmpty()) marks.add(redo.removeAt(redo.lastIndex))
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF245A9A),
            surface = Color(0xFFF4F5F7),
            background = Color(0xFFE8EBEF)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFFE8EBEF))
        ) {
            // Classic Paint-inspired title/menu strip
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFFDCE8F5)).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Brush, contentDescription = null, tint = Color(0xFF245A9A))
                Spacer(Modifier.width(8.dp))
                Text("Pocket Paint", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Color(0xFF20364D))
                Spacer(Modifier.weight(1f))
                Text("Untitled", color = Color(0xFF536579), fontSize = 13.sp)
            }

            // Tool ribbon
            Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolButton("Pencil", selectedTool == Tool.PENCIL, Icons.Default.Edit) { selectedTool = Tool.PENCIL }
                    ToolButton("Eraser", selectedTool == Tool.ERASER, Icons.Default.AutoFixNormal) { selectedTool = Tool.ERASER }
                    ToolButton("Line", selectedTool == Tool.LINE, Icons.Default.ShowChart) { selectedTool = Tool.LINE }
                    ToolButton("Rectangle", selectedTool == Tool.RECTANGLE, Icons.Default.Rectangle) { selectedTool = Tool.RECTANGLE }
                    ToolButton("Oval", selectedTool == Tool.OVAL, Icons.Default.Circle) { selectedTool = Tool.OVAL }
                    VerticalDivider(Modifier.height(34.dp))
                    IconButton(onClick = { undo() }, enabled = marks.isNotEmpty()) { Icon(Icons.Default.Undo, "Undo") }
                    IconButton(onClick = { redoAction() }, enabled = redo.isNotEmpty()) { Icon(Icons.Default.Redo, "Redo") }
                    IconButton(onClick = { marks.clear(); redo.clear(); activeMark = null }) { Icon(Icons.Default.DeleteSweep, "Clear canvas") }
                    Button(onClick = { saveArtwork(context, marks.toList(), canvasSize.width, canvasSize.height); Toast.makeText(context, "Saved to Pictures/PocketPaint", Toast.LENGTH_LONG).show() }) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Save")
                    }
                }
                Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Size", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = strokeWidth, onValueChange = { strokeWidth = it },
                        valueRange = 1f..30f, modifier = Modifier.widthIn(min = 100.dp, max = 190.dp).weight(1f)
                    )
                    Text("${strokeWidth.toInt()} px", fontSize = 12.sp)
                    Text("Color", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(Color.Black, Color.White, Color.Red, Color(0xFFFF9800), Color.Yellow,
                            Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color(0xFF795548)).forEach { color ->
                            Box(
                                Modifier.size(23.dp).background(color, RoundedCornerShape(4.dp))
                                    .border(if (selectedColor == color) 2.dp else 1.dp, if (selectedColor == color) Color(0xFF245A9A) else Color.LightGray, RoundedCornerShape(4.dp))
                                    .pointerInput(color) { detectTapGestures { selectedColor = color } }
                            )
                        }
                    }
                }
            }

            // Drawing workspace
            Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.Center) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().background(Color(0xFFD4D9DF), RoundedCornerShape(5.dp)).padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val canvasWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val canvasHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White)
                            .pointerInput(selectedTool, selectedColor, strokeWidth) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val color = if (selectedTool == Tool.ERASER) Color.White else selectedColor
                                        activeMark = Mark(selectedTool, listOf(start), color, if (selectedTool == Tool.ERASER) strokeWidth * 3f else strokeWidth)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val current = activeMark ?: return@detectDragGestures
                                        activeMark = if (current.tool == Tool.PENCIL || current.tool == Tool.ERASER) {
                                            current.copy(points = current.points + change.position)
                                        } else {
                                            current.copy(points = listOf(current.points.first(), change.position))
                                        }
                                    },
                                    onDragEnd = {
                                        activeMark?.let { marks.add(it); redo.clear() }
                                        activeMark = null
                                    }
                                )
                            }
                            .pointerInput(selectedTool, selectedColor, strokeWidth) {
                                detectTapGestures { point ->
                                    if (selectedTool == Tool.PENCIL || selectedTool == Tool.ERASER) {
                                        val c = if (selectedTool == Tool.ERASER) Color.White else selectedColor
                                        marks.add(Mark(selectedTool, listOf(point, point + Offset(0.1f, 0.1f)), c, if (selectedTool == Tool.ERASER) strokeWidth * 3f else strokeWidth))
                                        redo.clear()
                                    }
                                }
                            }
                    ) {
                        val all = marks.toList() + listOfNotNull(activeMark)
                        all.forEach { mark -> drawMark(mark) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(label: String, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (selected) Color(0xFFCFE2F8) else Color(0xFFF2F4F7),
            contentColor = Color(0xFF26384A)
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 12.sp)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMark(mark: Mark) {
    if (mark.points.isEmpty()) return
    val p = mark.points
    val color = mark.color
    val width = mark.width
    when (mark.tool) {
        Tool.PENCIL, Tool.ERASER -> {
            val path = Path().apply {
                moveTo(p.first().x, p.first().y)
                p.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Tool.LINE -> if (p.size >= 2) drawLine(color, p.first(), p.last(), width, cap = StrokeCap.Round)
        Tool.RECTANGLE -> if (p.size >= 2) {
            val left = min(p.first().x, p.last().x)
            val top = min(p.first().y, p.last().y)
            drawRect(color, Offset(left, top), Size(kotlin.math.abs(p.last().x-p.first().x), kotlin.math.abs(p.last().y-p.first().y)), style = Stroke(width))
        }
        Tool.OVAL -> if (p.size >= 2) {
            val left = min(p.first().x, p.last().x)
            val top = min(p.first().y, p.last().y)
            drawOval(color, Offset(left, top), Size(kotlin.math.abs(p.last().x-p.first().x), kotlin.math.abs(p.last().y-p.first().y)), style = Stroke(width))
        }
    }
}

private fun saveArtwork(context: android.content.Context, marks: List<Mark>, sourceWidth: Int, sourceHeight: Int) {
    val width = 1600
    val height = 1000
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = NativeCanvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    val scaleX = width / sourceWidth.coerceAtLeast(1).toFloat()
    val scaleY = height / sourceHeight.coerceAtLeast(1).toFloat()
    marks.forEach { mark ->
        val paint = NativePaint().apply {
            color = mark.color.toArgb()
            strokeWidth = mark.width * ((scaleX + scaleY) / 2f)
            style = NativePaint.Style.STROKE
            strokeCap = NativePaint.Cap.ROUND
            strokeJoin = NativePaint.Join.ROUND
            isAntiAlias = true
        }
        val pts = mark.points
        if (pts.isNotEmpty()) {
            val path = NativePath()
            path.moveTo(pts.first().x * scaleX, pts.first().y * scaleY)
            pts.drop(1).forEach { path.lineTo(it.x * scaleX, it.y * scaleY) }
            when (mark.tool) {
                Tool.PENCIL, Tool.ERASER, Tool.LINE -> canvas.drawPath(path, paint)
                Tool.RECTANGLE, Tool.OVAL -> if (pts.size >= 2) {
                    val l = min(pts.first().x, pts.last().x) * scaleX
                    val t = min(pts.first().y, pts.last().y) * scaleY
                    val r = kotlin.math.max(pts.first().x, pts.last().x) * scaleX
                    val b = kotlin.math.max(pts.first().y, pts.last().y) * scaleY
                    if (mark.tool == Tool.RECTANGLE) canvas.drawRect(l, t, r, b, paint)
                    else canvas.drawOval(RectF(l, t, r, b), paint)
                }
            }
        }
    }

    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "PocketPaint_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PocketPaint")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
    context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
}
