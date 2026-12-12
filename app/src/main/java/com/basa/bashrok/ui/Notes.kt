package com.basa.bashrok.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.basa.bashrok.data.Attachment
import com.basa.bashrok.data.CheckItem
import com.basa.bashrok.data.Note
import com.basa.bashrok.data.Store
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.sqrt

@Composable
fun rememberBitmap(path: String, sample: Int = 1): ImageBitmap? = remember(path, sample) {
    try {
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

// ---------------- lista bilješki ----------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesList(onOpen: (Long) -> Unit, onAdd: () -> Unit) {
    var filter by remember { mutableIntStateOf(0) } // 0 aktivne, 1 završene, 2 sve
    val all = Store.notes.toList()
    val list = when (filter) {
        0 -> all.filter { !it.done }
        1 -> all.filter { it.done }
        else -> all
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassChip("Aktivne · ${all.count { !it.done }}", filter == 0) { filter = 0 }
            GlassChip("Završene · ${all.count { it.done }}", filter == 1, Accents[3]) { filter = 1 }
            GlassChip("Sve", filter == 2, Accents[1]) { filter = 2 }
        }
        if (all.isEmpty()) {
            EmptyState("📝", "Nema bilješki", "Liste za štikliranje, glasovne bilješke i crteži sa S Pen-om – sve na jednom mjestu.", "Nova bilješka", onAdd)
            return@Column
        }
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (filter == 0) "Sve je završeno 🎉" else "Još ništa ovdje", color = TextMid, fontSize = 16.sp)
            }
            return@Column
        }
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 150.dp),
            verticalItemSpacing = 12.dp,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(list, key = { it.id }) { n -> NoteCard(n) { onOpen(n.id) } }
        }
    }
}

@Composable
private fun NoteCard(n: Note, onClick: () -> Unit) {
    val col = accent(n.colorIdx)
    val doneCount = n.items.count { it.done }
    val drawings = n.attachments.filter { it.type == "drawing" }
    val audios = n.attachments.count { it.type == "audio" }
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(onClick = onClick)
            .glass(RoundedCornerShape(22.dp), col, if (n.done) 0.8f else 1.5f)
            .graphicsLayer { alpha = if (n.done) 0.7f else 1f }
            .padding(14.dp)
    ) {
        drawings.firstOrNull()?.let { d ->
            val bmp = rememberBitmap(d.path, 4)
            if (bmp != null) {
                Image(
                    bmp, null,
                    Modifier.fillMaxWidth().aspectRatio(1.3f).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                n.title.ifBlank { "Bez naslova" },
                Modifier.weight(1f),
                color = if (n.title.isBlank()) TextLow else TextHi,
                fontSize = 16.sp, fontWeight = FontWeight.Bold,
                textDecoration = if (n.done) TextDecoration.LineThrough else null,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (n.done) Text("✓", color = Accents[3], fontWeight = FontWeight.Bold)
        }
        if (n.text.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(n.text, color = TextMid, fontSize = 13.sp, maxLines = 5, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
        }
        if (n.items.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            n.items.take(4).forEach { ci ->
                Text(
                    (if (ci.done) "☑ " else "☐ ") + ci.text,
                    color = if (ci.done) TextLow else TextMid, fontSize = 13.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (ci.done) TextDecoration.LineThrough else null
                )
            }
            if (n.items.size > 4) Text("+${n.items.size - 4} još", color = TextLow, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            ProgressBar(doneCount.toFloat() / n.items.size, col, height = 4.dp)
        }
        if (audios > 0 || drawings.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (audios > 0) MiniTag("🎙 $audios")
                if (drawings.isNotEmpty()) MiniTag("✏️ ${drawings.size}")
                if (n.items.isNotEmpty()) MiniTag("$doneCount/${n.items.size}")
            }
        }
    }
}

@Composable
private fun MiniTag(text: String) {
    Box(Modifier.glass(RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, color = TextMid, fontSize = 11.sp)
    }
}

// ---------------- uređivanje bilješke ----------------

@Composable
fun NoteEditor(id: Long, onBack: () -> Unit, onDraw: () -> Unit, onViewImage: (Long) -> Unit) {
    val ctx = LocalContext.current
    val note = Store.note(id)
    if (note == null) {
        Box(Modifier.fillMaxSize())
        return
    }
    val col = accent(note.colorIdx)
    fun update(n: Note) = Store.upsertNote(n.copy(updatedMillis = System.currentTimeMillis()))

    val recorder = remember { Recorder(ctx) }
    var recording by remember { mutableStateOf(false) }
    var newItem by remember { mutableStateOf("") }
    var askDelete by remember { mutableStateOf(false) }

    fun startRec() {
        AudioPlayer.stop()
        if (recorder.start()) recording = true
        else Toast.makeText(ctx, "Mikrofon nije dostupan", Toast.LENGTH_SHORT).show()
    }

    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec() else Toast.makeText(ctx, "Treba dozvola za mikrofon", Toast.LENGTH_SHORT).show()
    }

    DisposableEffect(Unit) {
        onDispose {
            if (recording) recorder.cancel()
            AudioPlayer.stop()
        }
    }

    fun addItem() {
        val t = newItem.trim()
        if (t.isEmpty()) return
        val cur = Store.note(id) ?: return
        update(cur.copy(items = cur.items + CheckItem(Store.newId(), t, false)))
        newItem = ""
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar("", onBack) {
                GlassIcon(
                    icon = Icons.Filled.Check,
                    tint = if (note.done) Accents[3] else Color.White,
                    strength = if (note.done) 2.6f else 1f,
                    onClick = {
                        update(note.copy(done = !note.done))
                        Toast.makeText(ctx, if (!note.done) "Bilješka završena ✓" else "Vraćeno u aktivne", Toast.LENGTH_SHORT).show()
                    }
                )
                GlassIcon(icon = Icons.Filled.Delete, iconColor = Danger, onClick = { askDelete = true })
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                BasicTextField(
                    value = note.title,
                    onValueChange = { update(note.copy(title = it)) },
                    textStyle = TextStyle(color = TextHi, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold),
                    cursorBrush = SolidColor(col),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    decorationBox = { inner ->
                        Box {
                            if (note.title.isEmpty()) Text("Naslov", color = TextLow, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                            inner()
                        }
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    Accents.forEachIndexed { i, a ->
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(a)
                                .border(if (i == note.colorIdx) 2.5.dp else 0.dp, Color.White, CircleShape)
                                .clickable { update(note.copy(colorIdx = i)) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassField(note.text, { update(note.copy(text = it)) }, "Piši bilješku…", singleLine = false, minLines = 4, style = TextStyle(fontSize = 16.sp, lineHeight = 23.sp))

                // ---- lista ----
                SectionLabel("Lista za štikliranje")
                if (note.items.isNotEmpty()) {
                    val done = note.items.count { it.done }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                        ProgressBar(done.toFloat() / note.items.size, col, Modifier.weight(1f))
                        Text("  $done/${note.items.size}", color = TextMid, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp)).padding(vertical = 4.dp)) {
                    note.items.forEach { item ->
                        CheckRow(
                            item, col,
                            onToggle = { update(note.copy(items = note.items.map { if (it.id == item.id) it.copy(done = !it.done) else it })) },
                            onText = { t -> update(note.copy(items = note.items.map { if (it.id == item.id) it.copy(text = t) else it })) },
                            onDelete = { update(note.copy(items = note.items.filter { it.id != item.id })) }
                        )
                    }
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("＋", color = col, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { addItem() })
                        Spacer(Modifier.width(12.dp))
                        BasicTextField(
                            value = newItem,
                            onValueChange = { newItem = it },
                            singleLine = true,
                            textStyle = TextStyle(color = TextHi, fontSize = 16.sp),
                            cursorBrush = SolidColor(col),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { addItem() }),
                            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                            decorationBox = { inner ->
                                Box {
                                    if (newItem.isEmpty()) Text("Dodaj stavku…", color = TextLow, fontSize = 16.sp)
                                    inner()
                                }
                            }
                        )
                    }
                }
                if (note.items.isNotEmpty() && note.items.all { it.done } && !note.done) {
                    Spacer(Modifier.height(10.dp))
                    GlassButton("Sve štiklirano – završi bilješku", Modifier.fillMaxWidth(), tint = Accents[3], strength = 2.4f, leading = "🎉") {
                        update(note.copy(done = true))
                    }
                }

                // ---- prilozi ----
                SectionLabel("Objasni glasom ili crtežom")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassButton("Snimi audio", Modifier.weight(1f), tint = Danger, strength = 1.8f, leading = "🎙") {
                        if (recording) return@GlassButton
                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRec()
                        else micPerm.launch(Manifest.permission.RECORD_AUDIO)
                    }
                    GlassButton("Nacrtaj", Modifier.weight(1f), tint = Accents[1], strength = 1.8f, leading = "✏️") {
                        AudioPlayer.stop(); onDraw()
                    }
                }
                Spacer(Modifier.height(12.dp))
                val drawings = note.attachments.filter { it.type == "drawing" }
                val audios = note.attachments.filter { it.type == "audio" }
                if (drawings.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        drawings.forEach { d ->
                            val bmp = rememberBitmap(d.path, 4)
                            Box(
                                Modifier.size(130.dp).pressScale { onViewImage(d.id) }.glass(RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                else Text("✏️", fontSize = 30.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                audios.forEachIndexed { i, a ->
                    AudioRow(a, i + 1, col) {
                        if (AudioPlayer.current == a.path) AudioPlayer.stop()
                        File(a.path).delete()
                        val cur = Store.note(id) ?: return@AudioRow
                        update(cur.copy(attachments = cur.attachments.filter { it.id != a.id }))
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(140.dp))
                Spacer(Modifier.navigationBarsPadding())
            }
        }

        AnimatedVisibility(
            visible = recording,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            RecordPanel(
                recorder,
                onStop = {
                    recording = false
                    val res = recorder.stop()
                    if (res != null && res.second > 500) {
                        val cur = Store.note(id)
                        if (cur != null) update(
                            cur.copy(attachments = cur.attachments + Attachment(Store.newId(), "audio", res.first.absolutePath, res.second, System.currentTimeMillis()))
                        )
                    } else {
                        res?.first?.delete()
                        Toast.makeText(ctx, "Snimak je prekratak", Toast.LENGTH_SHORT).show()
                    }
                },
                onCancel = { recording = false; recorder.cancel() }
            )
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = DialogBg,
            title = { Text("Obrisati bilješku?") },
            text = { Text("Obrisaće se i svi audio snimci i crteži u njoj.") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    AudioPlayer.stop()
                    Store.deleteNote(id)
                    onBack()
                }) { Text("Obriši", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Otkaži") } }
        )
    }
}

@Composable
private fun CheckRow(item: CheckItem, color: Color, onToggle: () -> Unit, onText: (String) -> Unit, onDelete: () -> Unit) {
    val fill by animateFloatAsState(if (item.done) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "chk")
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .border(1.5.dp, if (item.done) color else Color.White.copy(alpha = 0.5f), CircleShape)
                .background(color.copy(alpha = fill.coerceIn(0f, 1f)))
                .clickable { onToggle() },
            contentAlignment = Alignment.Center
        ) {
            if (fill > 0.02f) Icon(
                Icons.Filled.Check, null, tint = Color.White,
                modifier = Modifier.size(16.dp).graphicsLayer { scaleX = fill; scaleY = fill }
            )
        }
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = item.text,
            onValueChange = onText,
            textStyle = TextStyle(
                color = if (item.done) TextLow else TextHi,
                fontSize = 16.sp,
                textDecoration = if (item.done) TextDecoration.LineThrough else null
            ),
            cursorBrush = SolidColor(color),
            modifier = Modifier.weight(1f).padding(vertical = 10.dp)
        )
        Icon(
            Icons.Filled.Close, null, tint = TextLow,
            modifier = Modifier.size(20.dp).clickable { onDelete() }
        )
    }
}

@Composable
private fun AudioRow(a: Attachment, index: Int, color: Color, onDelete: () -> Unit) {
    val playing = AudioPlayer.current == a.path
    val isPaused = playing && AudioPlayer.paused
    var prog by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (!playing) prog = 0f
        while (playing) {
            prog = AudioPlayer.progress(); delay(100)
        }
    }
    Row(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp), color, if (playing) 1.8f else 1f).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(46.dp).pressScale { AudioPlayer.toggle(a.path) }.clip(CircleShape).background(color),
            contentAlignment = Alignment.Center
        ) {
            if (playing && !isPaused) PauseGlyph()
            else Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Glasovna bilješka $index", color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            ProgressBar(prog, color, height = 4.dp)
            Spacer(Modifier.height(4.dp))
            Text(
                if (playing) "${fmtDur((prog * a.durationMs).toLong())} / ${fmtDur(a.durationMs)}" else fmtDur(a.durationMs),
                color = TextLow, fontSize = 12.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Filled.Delete, null, tint = TextLow, modifier = Modifier.size(22.dp).clickable { onDelete() })
    }
}

@Composable
private fun RecordPanel(recorder: Recorder, onStop: () -> Unit, onCancel: () -> Unit) {
    val now = rememberNow(250)
    val amps = remember { mutableStateListOf<Float>() }
    LaunchedEffect(Unit) {
        while (true) {
            val a = sqrt(recorder.amplitude() / 32767f)
            amps.add(a.coerceIn(0.05f, 1f))
            if (amps.size > 40) amps.removeAt(0)
            delay(80)
        }
    }
    val blink by rememberInfiniteTransition(label = "rec").animateFloat(
        0.3f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "blink"
    )
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(14.dp)
            .glass(RoundedCornerShape(30.dp), Danger, 1.4f, base = Color(0xE60E0E18))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).graphicsLayer { alpha = blink }.clip(CircleShape).background(Danger))
            Spacer(Modifier.width(10.dp))
            Text("Snimanje", color = TextHi, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text(fmtDur((now - recorder.startedAt).coerceAtLeast(0)), color = TextHi, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(14.dp))
        Canvas(Modifier.fillMaxWidth().height(54.dp)) {
            val n = 40
            val gap = size.width / n
            val bw = gap * 0.55f
            amps.forEachIndexed { i, v ->
                val h = size.height * v
                drawRoundRect(
                    Color.White.copy(alpha = 0.35f + 0.65f * v),
                    topLeft = Offset(i * gap, (size.height - h) / 2f),
                    size = Size(bw, h),
                    cornerRadius = CornerRadius(bw / 2f)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassButton("Otkaži", Modifier.weight(1f), onClick = onCancel)
            GlassButton("Sačuvaj", Modifier.weight(1f), tint = Danger, strength = 3f, leading = "⏹", onClick = onStop)
        }
    }
}

// ---------------- pregled crteža ----------------

@Composable
fun ImageViewer(noteId: Long, attId: Long, onBack: () -> Unit) {
    val note = Store.note(noteId)
    val att = note?.attachments?.firstOrNull { it.id == attId }
    if (note == null || att == null) {
        Box(Modifier.fillMaxSize()); return
    }
    var askDelete by remember { mutableStateOf(false) }
    val bmp = rememberBitmap(att.path, 1)
    Column(Modifier.fillMaxSize()) {
        TopBar("Crtež", onBack) {
            GlassIcon(icon = Icons.Filled.Delete, iconColor = Danger, onClick = { askDelete = true })
        }
        Box(
            Modifier.fillMaxSize().navigationBarsPadding().padding(16.dp).glass(RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.Fit)
        }
    }
    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = DialogBg,
            title = { Text("Obrisati crtež?") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    File(att.path).delete()
                    Store.upsertNote(note.copy(attachments = note.attachments.filter { it.id != attId }))
                    onBack()
                }) { Text("Obriši", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Otkaži") } }
        )
    }
}
