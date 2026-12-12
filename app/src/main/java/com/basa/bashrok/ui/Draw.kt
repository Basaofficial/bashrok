package com.basa.bashrok.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basa.bashrok.data.Attachment
import com.basa.bashrok.data.Store
import java.io.File

class InkStroke(
    val pts: List<Offset>,
    val ws: List<Float>,
    val color: Color,
    val eraser: Boolean,
    val marker: Boolean,
)

private val PEN_COLORS = listOf(
    Color.White, Color(0xFF111111), Color(0xFF3DD6F5), Color(0xFF8A5CFF),
    Color(0xFFFF5C9A), Color(0xFFFF4D4D), Color(0xFFFFB547), Color(0xFFFFEB3B), Color(0xFF4ADE80),
)

// pozadine: 0 tamna, 1 bijeli papir, 2 kockice
private val BG_DARK = Color(0xFF12121C)
private val BG_PAPER = Color(0xFFF8F7F2)
private val GRID_LINE = Color(0x334A7BD0)

private fun DrawScope.drawBackground(bg: Int, gridPx: Float) {
    drawRect(if (bg == 0) BG_DARK else BG_PAPER)
    if (bg == 2) {
        var x = gridPx
        while (x < size.width) { drawLine(GRID_LINE, Offset(x, 0f), Offset(x, size.height), 1.5f); x += gridPx }
        var y = gridPx
        while (y < size.height) { drawLine(GRID_LINE, Offset(0f, y), Offset(size.width, y), 1.5f); y += gridPx }
    }
}

private fun DrawScope.drawInk(pts: List<Offset>, ws: List<Float>, color: Color, eraser: Boolean, marker: Boolean) {
    if (pts.isEmpty()) return
    val blend = if (eraser) BlendMode.Clear else BlendMode.SrcOver
    val c = if (eraser) Color.Black else color
    if (pts.size == 1) {
        drawCircle(c, radius = ws[0] / 2f, center = pts[0], blendMode = blend)
        return
    }
    if (eraser || marker) {
        val path = Path()
        path.moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) {
            val m = (pts[i - 1] + pts[i]) / 2f
            path.quadraticBezierTo(pts[i - 1].x, pts[i - 1].y, m.x, m.y)
        }
        path.lineTo(pts.last().x, pts.last().y)
        drawPath(path, c, style = Stroke(ws[0], cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = blend)
    } else {
        for (i in 1 until pts.size) {
            drawLine(c, pts[i - 1], pts[i], (ws[i - 1] + ws[i]) / 2f, StrokeCap.Round)
        }
    }
}

private fun renderToBitmap(w: Int, h: Int, strokes: List<InkStroke>, bg: Int, gridPx: Float): Bitmap {
    // sloj s potezima (gumica briše samo poteze, ne pozadinu)
    val layer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val lc = android.graphics.Canvas(layer)
    for (s in strokes) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = s.color.toArgb()
            if (s.eraser) xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        if (s.pts.size == 1) {
            p.style = Paint.Style.FILL
            lc.drawCircle(s.pts[0].x, s.pts[0].y, s.ws[0] / 2f, p)
            continue
        }
        if (s.eraser || s.marker) {
            val path = android.graphics.Path()
            path.moveTo(s.pts[0].x, s.pts[0].y)
            for (i in 1 until s.pts.size) {
                val m = (s.pts[i - 1] + s.pts[i]) / 2f
                path.quadTo(s.pts[i - 1].x, s.pts[i - 1].y, m.x, m.y)
            }
            path.lineTo(s.pts.last().x, s.pts.last().y)
            p.strokeWidth = s.ws[0]
            lc.drawPath(path, p)
        } else {
            for (i in 1 until s.pts.size) {
                p.strokeWidth = (s.ws[i - 1] + s.ws[i]) / 2f
                lc.drawLine(s.pts[i - 1].x, s.pts[i - 1].y, s.pts[i].x, s.pts[i].y, p)
            }
        }
    }
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val oc = android.graphics.Canvas(out)
    oc.drawColor(if (bg == 0) BG_DARK.toArgb() else BG_PAPER.toArgb())
    if (bg == 2) {
        val gp = Paint().apply { color = GRID_LINE.toArgb(); strokeWidth = 1.5f }
        var x = gridPx
        while (x < w) { oc.drawLine(x, 0f, x, h.toFloat(), gp); x += gridPx }
        var y = gridPx
        while (y < h) { oc.drawLine(0f, y, w.toFloat(), y, gp); y += gridPx }
    }
    oc.drawBitmap(layer, 0f, 0f, null)
    layer.recycle()
    return out
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DrawScreen(noteId: Long, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val density = LocalDensity.current.density
    val strokes = remember { mutableStateListOf<InkStroke>() }
    val redo = remember { mutableStateListOf<InkStroke>() }
    val curPts = remember { mutableStateListOf<Offset>() }
    val curWs = remember { mutableStateListOf<Float>() }
    var curEraser by remember { mutableStateOf(false) }
    var color by remember { mutableStateOf(Color.White) }
    var width by remember { mutableFloatStateOf(4f) }
    var tool by remember { mutableIntStateOf(0) } // 0 olovka, 1 marker, 2 gumica
    var bg by remember { mutableIntStateOf(0) }
    var penOnly by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var askExit by remember { mutableStateOf(false) }
    var askClear by remember { mutableStateOf(false) }
    val gridPx = 28f * density

    fun currentColor(): Color = if (tool == 1) color.copy(alpha = 0.38f) else color

    fun addPt(x: Float, y: Float, pressure: Float, stylus: Boolean) {
        val o = Offset(x, y)
        if (curPts.isNotEmpty() && (curPts.last() - o).getDistance() < 1.5f) return
        val base = width * density * when {
            curEraser -> 4f
            tool == 1 -> 3f
            else -> 1f
        }
        // pritisak S Pen-a = deblja/tanja linija
        val target = if (stylus && tool == 0 && !curEraser) base * (0.25f + 1.15f * pressure.coerceIn(0f, 1f)) else base
        val w = if (curWs.isEmpty()) target else curWs.last() * 0.55f + target * 0.45f
        curPts.add(o); curWs.add(w)
    }

    fun finishStroke() {
        if (curPts.isNotEmpty()) {
            strokes.add(InkStroke(curPts.toList(), curWs.toList(), if (curEraser) Color.Transparent else currentColor(), curEraser, tool == 1 && !curEraser))
            redo.clear()
        }
        curPts.clear(); curWs.clear()
    }

    fun save() {
        if (strokes.isEmpty() || canvasSize.width == 0) { onClose(); return }
        try {
            val bmp = renderToBitmap(canvasSize.width, canvasSize.height, strokes.toList(), bg, gridPx)
            val dir = File(ctx.filesDir, "drawings").apply { mkdirs() }
            val f = File(dir, "crtez_${System.currentTimeMillis()}.png")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            val n = Store.note(noteId)
            if (n != null) {
                val now = System.currentTimeMillis()
                Store.upsertNote(n.copy(attachments = n.attachments + Attachment(Store.newId(), "drawing", f.absolutePath, 0, now), updatedMillis = now))
            }
            Toast.makeText(ctx, "Crtež sačuvan u bilješku", Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
            Toast.makeText(ctx, "Greška pri spašavanju crteža", Toast.LENGTH_SHORT).show()
        }
        onClose()
    }

    BackHandler { if (strokes.isEmpty()) onClose() else { askExit = true } }

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) { drawBackground(bg, gridPx) }
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .pointerInteropFilter { e ->
                    val toolType = e.getToolType(0)
                    val stylus = toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER
                    if (penOnly && !stylus) return@pointerInteropFilter false
                    when (e.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            // dugme na S Pen-u ili gumica na olovci = briši
                            val sideButton = (e.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0
                            curEraser = tool == 2 || toolType == MotionEvent.TOOL_TYPE_ERASER || sideButton
                            curPts.clear(); curWs.clear()
                            addPt(e.x, e.y, e.pressure, stylus)
                        }

                        MotionEvent.ACTION_MOVE -> {
                            for (h in 0 until e.historySize) addPt(e.getHistoricalX(h), e.getHistoricalY(h), e.getHistoricalPressure(h), stylus)
                            addPt(e.x, e.y, e.pressure, stylus)
                        }

                        MotionEvent.ACTION_UP -> finishStroke()
                        MotionEvent.ACTION_CANCEL -> { curPts.clear(); curWs.clear() }
                    }
                    true
                }
        ) {
            for (s in strokes) drawInk(s.pts, s.ws, s.color, s.eraser, s.marker)
            if (curPts.isNotEmpty()) drawInk(curPts.toList(), curWs.toList(), if (curEraser) Color.Transparent else currentColor(), curEraser, tool == 1 && !curEraser)
        }

        // ---- gornja traka ----
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassIcon(icon = Icons.Filled.Close, tint = base(bg), iconColor = ink(bg), onClick = { if (strokes.isEmpty()) onClose() else { askExit = true } })
            Spacer(Modifier.weight(1f))
            GlassIcon(glyph = "↶", tint = base(bg), iconColor = ink(bg), enabled = strokes.isNotEmpty(), onClick = {
                if (strokes.isNotEmpty()) redo.add(strokes.removeAt(strokes.lastIndex))
            })
            GlassIcon(glyph = "↷", tint = base(bg), iconColor = ink(bg), enabled = redo.isNotEmpty(), onClick = {
                if (redo.isNotEmpty()) strokes.add(redo.removeAt(redo.lastIndex))
            })
            GlassIcon(glyph = "🗑", tint = base(bg), iconColor = ink(bg), enabled = strokes.isNotEmpty(), onClick = { askClear = true })
            GlassButton("Sačuvaj", tint = Accents[0], strength = 3.5f, onClick = { save() })
        }

        // ---- donja traka s alatima ----
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(12.dp)
                .glass(RoundedCornerShape(28.dp), base = Color(0xD90E0E18))
                .padding(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassChip("✒️ Olovka", tool == 0) { tool = 0 }
                GlassChip("🖍 Marker", tool == 1, Accents[4]) { tool = 1 }
                GlassChip("⌫ Gumica", tool == 2, Danger) { tool = 2 }
            }
            Spacer(Modifier.size(12.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PEN_COLORS.forEach { c ->
                    val sel = c == color && tool != 2
                    Box(
                        Modifier
                            .size(if (sel) 34.dp else 28.dp)
                            .pressScale { color = c; if (tool == 2) tool = 0 }
                            .clip(CircleShape)
                            .background(c)
                            .border(if (sel) 3.dp else 1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.3f), CircleShape)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Debljina", color = TextMid, fontSize = 13.sp, modifier = Modifier.width(70.dp))
                Slider(
                    value = width,
                    onValueChange = { width = it },
                    valueRange = 1f..20f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Accents[0], inactiveTrackColor = Color.White.copy(alpha = 0.15f))
                )
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size((width * 1.6f).dp.coerceAtMost(32.dp)).clip(CircleShape).background(if (tool == 2) Color.White.copy(alpha = 0.4f) else color))
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassChip("🌑 Tamna", bg == 0, Accents[1]) { bg = 0 }
                GlassChip("📄 Papir", bg == 1, Accents[1]) { bg = 1; if (color == Color.White) color = Color(0xFF111111) }
                GlassChip("▦ Kockice", bg == 2, Accents[1]) { bg = 2; if (color == Color.White) color = Color(0xFF111111) }
                GlassChip(if (penOnly) "🖊 Samo S Pen ✓" else "🖊 Samo S Pen", penOnly, Accents[3]) { penOnly = !penOnly }
            }
            Text(
                "Savjet: drži dugme na S Pen-u dok crtaš = gumica",
                color = TextLow, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp)
            )
        }
    }

    if (askExit) {
        AlertDialog(
            onDismissRequest = { askExit = false },
            containerColor = DialogBg,
            title = { Text("Sačuvati crtež?") },
            text = { Text("Crtež će se dodati u bilješku.") },
            confirmButton = { TextButton(onClick = { askExit = false; save() }) { Text("Sačuvaj") } },
            dismissButton = { TextButton(onClick = { askExit = false; onClose() }) { Text("Odbaci", color = Danger) } }
        )
    }
    if (askClear) {
        AlertDialog(
            onDismissRequest = { askClear = false },
            containerColor = DialogBg,
            title = { Text("Obrisati sve?") },
            confirmButton = { TextButton(onClick = { askClear = false; strokes.clear(); redo.clear() }) { Text("Obriši", color = Danger) } },
            dismissButton = { TextButton(onClick = { askClear = false }) { Text("Otkaži") } }
        )
    }
}

/** Na svijetloj pozadini dugmad trebaju tamniji ton da se vide. */
private fun base(bg: Int): Color = if (bg == 0) Color.White else Color(0xFF6B6B80)
private fun ink(bg: Int): Color = if (bg == 0) Color.White else Color(0xFF22222E)
