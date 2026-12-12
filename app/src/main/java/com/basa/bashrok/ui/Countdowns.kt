package com.basa.bashrok.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basa.bashrok.alarm.AlarmScheduler
import com.basa.bashrok.alarm.Notifs
import com.basa.bashrok.alarm.dana
import com.basa.bashrok.data.Countdown
import com.basa.bashrok.data.Store
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// ---------------- pomoćne ----------------

private val DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy.")
private val DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy. 'u' HH:mm")
private val TIME = DateTimeFormatter.ofPattern("HH:mm")
private const val DAY = 86_400_000L

fun toDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
fun toTime(ms: Long): LocalTime = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0)
fun fmtDate(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DATE)
fun fmtDateTime(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DATE_TIME)

data class Remaining(
    val past: Boolean,
    val years: Int, val months: Int, val days: Int,
    val hours: Long, val minutes: Long, val seconds: Long,
    val totalDays: Long,
)

fun remaining(now: Long, end: Long): Remaining {
    if (end <= now) return Remaining(true, 0, 0, 0, 0, 0, 0, (now - end) / DAY)
    val z = ZoneId.systemDefault()
    val n = Instant.ofEpochMilli(now).atZone(z).toLocalDateTime()
    val e = Instant.ofEpochMilli(end).atZone(z).toLocalDateTime()
    var endDate = e.toLocalDate()
    var secs = Duration.between(n.toLocalTime(), e.toLocalTime()).seconds
    if (secs < 0) {
        endDate = endDate.minusDays(1); secs += 86_400
    }
    val p = Period.between(n.toLocalDate(), endDate)
    return Remaining(false, p.years, p.months, p.days, secs / 3600, (secs % 3600) / 60, secs % 60, (end - now) / DAY)
}

fun progressOf(c: Countdown, now: Long): Float {
    val total = (c.endMillis - c.startMillis).coerceAtLeast(1)
    return ((now - c.startMillis).toFloat() / total).coerceIn(0f, 1f)
}

private fun two(n: Long) = n.toString().padStart(2, '0')

// ---------------- lista ----------------

@Composable
fun CountdownList(now: Long, onOpen: (Long) -> Unit, onAdd: () -> Unit) {
    val list = Store.countdowns.sortedWith(compareBy<Countdown>({ it.endMillis <= now }, { it.endMillis }))
    if (list.isEmpty()) {
        EmptyState("⏳", "Nema rokova", "Dodaj vizu, registraciju, ugovor ili bilo koji rok – app broji umjesto tebe i zazvoni kad istekne.", "Dodaj rok", onAdd)
        return
    }
    val hero = list.first().takeIf { it.endMillis > now }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (hero != null) item(key = "hero") { HeroCountdown(hero, now) { onOpen(hero.id) } }
        val rest = if (hero != null) list.drop(1) else list
        if (rest.isNotEmpty()) item(key = "lbl") { SectionLabel(if (hero != null) "Ostali rokovi" else "Rokovi") }
        items(rest, key = { it.id }) { c -> CountdownCard(c, now, Modifier.animateItem()) { onOpen(c.id) } }
    }
}

@Composable
private fun HeroCountdown(c: Countdown, now: Long, onClick: () -> Unit) {
    val r = remaining(now, c.endMillis)
    val col = accent(c.colorIdx)
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(onClick = onClick)
            .glass(RoundedCornerShape(32.dp), col, 1.6f)
            .padding(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(c.emoji, fontSize = 26.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("SLJEDEĆI ROK", color = TextLow, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text(c.title, color = TextHi, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progressOf(c, now), col, 128.dp, 9.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(r.totalDays.toString(), color = TextHi, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                    Text(dana(r.totalDays), color = TextMid, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnitPill(r.years.toString(), "god")
                    UnitPill(r.months.toString(), "mj")
                    UnitPill(r.days.toString(), "dana")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnitPill(two(r.hours), "sati")
                    UnitPill(two(r.minutes), "min")
                    UnitPill(two(r.seconds), "sek")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Ističe ${fmtDateTime(c.endMillis)}", color = TextMid, fontSize = 13.sp)
    }
}

@Composable
private fun UnitPill(value: String, label: String, big: Boolean = false) {
    Column(
        Modifier
            .width(if (big) 84.dp else 50.dp)
            .glass(RoundedCornerShape(14.dp))
            .padding(vertical = if (big) 12.dp else 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (slideInVertically(tween(260)) { -it } + fadeIn(tween(260))) togetherWith
                        (slideOutVertically(tween(260)) { it } + fadeOut(tween(200)))
            },
            label = "digit"
        ) { v ->
            Text(v, color = TextHi, fontSize = if (big) 26.sp else 16.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = TextLow, fontSize = if (big) 12.sp else 10.sp)
    }
}

@Composable
private fun CountdownCard(c: Countdown, now: Long, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val r = remaining(now, c.endMillis)
    val col = if (r.past) Danger else accent(c.colorIdx)
    Column(
        modifier
            .fillMaxWidth()
            .pressScale(onClick = onClick)
            .glass(RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).glass(CircleShape, col, 2f), contentAlignment = Alignment.Center) {
                Text(c.emoji, fontSize = 22.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(c.title, color = TextHi, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (r.past) "Isteklo ${fmtDate(c.endMillis)}" else "Ističe ${fmtDate(c.endMillis)}",
                    color = TextLow, fontSize = 13.sp
                )
            }
            if (r.past) {
                Box(Modifier.glass(RoundedCornerShape(50), Danger, 2.5f).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("ISTEKLO", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                }
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Text(r.totalDays.toString(), color = TextHi, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (r.totalDays == 0L) "${two(r.hours)}:${two(r.minutes)}:${two(r.seconds)}" else dana(r.totalDays),
                        color = TextMid, fontSize = 12.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ProgressBar(progressOf(c, now), col)
    }
}

// ---------------- detalji ----------------

@Composable
fun CountdownDetail(id: Long, onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val ctx = LocalContext.current
    val c = Store.countdowns.firstOrNull { it.id == id }
    if (c == null) {
        Box(Modifier.fillMaxSize())
        return
    }
    val now = rememberNow(1000)
    val r = remaining(now, c.endMillis)
    val col = if (r.past) Danger else accent(c.colorIdx)
    var askDelete by remember { mutableStateOf(false) }
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(
        0.85f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse), label = "pulse"
    )

    Column(Modifier.fillMaxSize()) {
        TopBar("", onBack) {
            GlassIcon(icon = Icons.Filled.Edit, onClick = { onEdit(c.id) })
            GlassIcon(icon = Icons.Filled.Delete, iconColor = Danger, onClick = { askDelete = true })
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(c.emoji, fontSize = 46.sp)
            Text(c.title, color = TextHi, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            Box(Modifier.graphicsLayer { scaleX = pulse * 0.04f + 0.96f; scaleY = pulse * 0.04f + 0.96f }) {
                ProgressRing(if (r.past) 1f else progressOf(c, now), col, 250.dp, 14.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (r.past) {
                            Text("✓", color = TextHi, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                            Text("ISTEKLO", color = Danger, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                        } else {
                            Text(r.totalDays.toString(), color = TextHi, fontSize = 60.sp, fontWeight = FontWeight.ExtraBold)
                            Text("${dana(r.totalDays)} do isteka", color = TextMid, fontSize = 14.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            if (!r.past) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UnitPill(r.years.toString(), "godina", true)
                    UnitPill(r.months.toString(), "mjeseci", true)
                    UnitPill(r.days.toString(), "dana", true)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UnitPill(two(r.hours), "sati", true)
                    UnitPill(two(r.minutes), "minuta", true)
                    UnitPill(two(r.seconds), "sekundi", true)
                }
                Spacer(Modifier.height(14.dp))
                Text("Prošlo ${(progressOf(c, now) * 100).toInt()}% vremena", color = TextLow, fontSize = 13.sp)
            } else {
                Text(
                    if (r.totalDays == 0L) "Rok je istekao danas." else "Rok je istekao prije ${r.totalDays} ${dana(r.totalDays)}.",
                    color = TextMid, fontSize = 15.sp
                )
            }

            if (c.description.isNotBlank()) {
                SectionLabel("Opis", Modifier.fillMaxWidth())
                Text(
                    c.description,
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp)).padding(18.dp),
                    color = TextHi, fontSize = 15.sp, lineHeight = 22.sp
                )
            }

            SectionLabel("Detalji", Modifier.fillMaxWidth())
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 6.dp)) {
                InfoRow("Početak", fmtDate(c.startMillis))
                InfoRow("Ističe", fmtDateTime(c.endMillis))
                InfoRow(
                    "Upozorenje",
                    if (c.warnDays > 0) "${c.warnDays} ${dana(c.warnDays.toLong())} prije (${fmtDate(c.endMillis - c.warnDays * DAY)})" else "Isključeno"
                )
                InfoRow("Alarm", "Zvoni na dan isteka u ${Instant.ofEpochMilli(c.endMillis).atZone(ZoneId.systemDefault()).format(TIME)}", last = true)
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton("Testiraj alarm", Modifier.weight(1f), leading = "🔔") {
                    Notifs.show(ctx, c, true)
                    Toast.makeText(ctx, "Ovako će izgledati i zvučati alarm", Toast.LENGTH_SHORT).show()
                }
                GlassButton(if (r.past) "Produži" else "Uredi", Modifier.weight(1f), tint = col, strength = 2.4f, leading = "✏️") { onEdit(c.id) }
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = DialogBg,
            title = { Text("Obrisati rok?") },
            text = { Text("\"${c.title}\" i njegov alarm će biti obrisani.") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    AlarmScheduler.cancel(ctx, c.id)
                    Store.deleteCountdown(c.id)
                    onBack()
                }) { Text("Obriši", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Otkaži") } }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String, last: Boolean = false) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = TextLow, fontSize = 14.sp, modifier = Modifier.width(100.dp))
            Text(value, color = TextHi, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
        if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
    }
}

// ---------------- dodavanje / uređivanje ----------------

private val EMOJIS = listOf("🛂", "🪪", "🚗", "🏠", "📄", "💳", "🏥", "✈️", "🎓", "⚡", "🎂", "📱", "🔧", "⏳")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownEdit(id: Long?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val existing = remember(id) { id?.let { i -> Store.countdowns.firstOrNull { it.id == i } } }
    val zone = ZoneId.systemDefault()

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var emoji by remember { mutableStateOf(existing?.emoji ?: "🛂") }
    var color by remember { mutableIntStateOf(existing?.colorIdx ?: 0) }
    var exact by remember { mutableStateOf(existing != null) }
    var start by remember { mutableStateOf(existing?.let { toDate(it.startMillis) } ?: LocalDate.now()) }
    var years by remember { mutableIntStateOf(if (existing == null) 1 else 0) }
    var months by remember { mutableIntStateOf(0) }
    var days by remember { mutableIntStateOf(0) }
    var endDate by remember { mutableStateOf(existing?.let { toDate(it.endMillis) } ?: LocalDate.now().plusYears(1)) }
    var time by remember { mutableStateOf(existing?.let { toTime(it.endMillis) } ?: LocalTime.of(9, 0)) }
    var warn by remember { mutableIntStateOf(existing?.warnDays ?: 30) }
    var pick by remember { mutableIntStateOf(0) } // 1 početak, 2 kraj, 3 vrijeme
    val now = rememberNow(1000)

    val finalEnd: LocalDate = if (exact) endDate
    else start.plusYears(years.toLong()).plusMonths(months.toLong()).plusDays(days.toLong())
    val endMillis = finalEnd.atTime(time).atZone(zone).toInstant().toEpochMilli()
    val col = accent(color)

    fun save() {
        if (title.isBlank()) {
            Toast.makeText(ctx, "Upiši naziv roka", Toast.LENGTH_SHORT).show(); return
        }
        if (endMillis <= System.currentTimeMillis()) {
            Toast.makeText(ctx, "Datum isteka mora biti u budućnosti", Toast.LENGTH_SHORT).show(); return
        }
        val startMillis = when {
            existing != null && toDate(existing.startMillis) == start -> existing.startMillis
            start == LocalDate.now() -> System.currentTimeMillis()
            else -> start.atStartOfDay(zone).toInstant().toEpochMilli()
        }
        val c = Countdown(
            id = existing?.id ?: Store.newId(),
            title = title.trim(),
            description = desc.trim(),
            startMillis = startMillis,
            endMillis = endMillis,
            emoji = emoji,
            colorIdx = color,
            warnDays = warn,
            createdMillis = existing?.createdMillis ?: System.currentTimeMillis(),
        )
        Store.upsertCountdown(c)
        AlarmScheduler.schedule(ctx, c)
        Toast.makeText(ctx, "Alarm postavljen za ${fmtDateTime(endMillis)}", Toast.LENGTH_SHORT).show()
        onClose()
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(if (existing != null) "Uredi rok" else "Novi rok", onClose)
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            GlassField(title, { title = it }, "Naziv (npr. Viza, TÜV, Ugovor…)", style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.height(10.dp))
            GlassField(desc, { desc = it }, "Opis (opcionalno)", singleLine = false, minLines = 3)

            SectionLabel("Ikona")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EMOJIS.forEach { e ->
                    val sel = e == emoji
                    Box(
                        Modifier
                            .size(50.dp)
                            .pressScale { emoji = e }
                            .glass(CircleShape, if (sel) col else Color.White, if (sel) 2.6f else 1f),
                        contentAlignment = Alignment.Center
                    ) { Text(e, fontSize = 22.sp) }
                }
            }

            SectionLabel("Boja")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Accents.forEachIndexed { i, a ->
                    Box(
                        Modifier
                            .size(38.dp)
                            .pressScale { color = i }
                            .clip(CircleShape)
                            .background(a)
                            .border(if (i == color) 3.dp else 0.dp, Color.White, CircleShape)
                    )
                }
            }

            SectionLabel("Koliko traje")
            Row(Modifier.fillMaxWidth().glass(RoundedCornerShape(50)).padding(4.dp)) {
                SegItem("Trajanje", !exact, col, Modifier.weight(1f)) { exact = false }
                SegItem("Tačan datum", exact, col, Modifier.weight(1f)) { exact = true }
            }
            Spacer(Modifier.height(12.dp))
            if (!exact) {
                PickRow("Početak brojanja", if (start == LocalDate.now()) "Danas" else start.format(DATE)) { pick = 1 }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Triple(0, 6, 0) to "6 mj", Triple(1, 0, 0) to "1 god", Triple(2, 0, 0) to "2 god", Triple(3, 0, 0) to "3 god", Triple(5, 0, 0) to "5 god", Triple(0, 0, 30) to "30 dana")
                        .forEach { (t, lbl) ->
                            GlassChip(lbl, years == t.first && months == t.second && days == t.third, col) {
                                years = t.first; months = t.second; days = t.third
                            }
                        }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stepper("Godine", years, Modifier.weight(1f)) { years = it.coerceIn(0, 99) }
                    Stepper("Mjeseci", months, Modifier.weight(1f)) { months = it.coerceIn(0, 11) }
                    Stepper("Dani", days, Modifier.weight(1f)) { days = it.coerceIn(0, 365) }
                }
            } else {
                PickRow("Početak", if (start == LocalDate.now()) "Danas" else start.format(DATE)) { pick = 1 }
                Spacer(Modifier.height(10.dp))
                PickRow("Datum isteka", endDate.format(DATE)) { pick = 2 }
            }
            Spacer(Modifier.height(10.dp))
            PickRow("Vrijeme alarma", time.format(TIME)) { pick = 3 }

            SectionLabel("Upozori me i prije")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Ne", 1 to "1 dan", 7 to "7 dana", 30 to "30 dana", 90 to "90 dana").forEach { (d, lbl) ->
                    GlassChip(lbl, warn == d, col) { warn = d }
                }
            }

            // pregled
            Spacer(Modifier.height(20.dp))
            val r = remaining(now, endMillis)
            Column(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp), col, 1.8f).padding(18.dp)
            ) {
                Text("PREGLED", color = TextLow, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(6.dp))
                Text("$emoji ${title.ifBlank { "Rok" }}", color = TextHi, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Ističe ${fmtDateTime(endMillis)}", color = TextMid, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (r.past) "⚠️ Datum je u prošlosti"
                    else "Za ${r.totalDays} ${dana(r.totalDays)}  ·  ${r.years} g  ${r.months} mj  ${r.days} d",
                    color = if (r.past) Danger else TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(16.dp))
            GlassButton(
                if (existing != null) "Sačuvaj promjene" else "Pokreni odbrojavanje",
                Modifier.fillMaxWidth(), tint = col, strength = 3f, leading = "⏱"
            ) { save() }
            Spacer(Modifier.height(40.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }

    when (pick) {
        1, 2 -> {
            val init = if (pick == 1) start else endDate
            val st = rememberDatePickerState(initialSelectedDateMillis = init.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            val which = pick
            DatePickerDialog(
                onDismissRequest = { pick = 0 },
                confirmButton = {
                    TextButton(onClick = {
                        val sel = st.selectedDateMillis
                        if (sel != null) {
                            val d = Instant.ofEpochMilli(sel).atZone(ZoneOffset.UTC).toLocalDate()
                            if (which == 1) start = d else endDate = d
                        }
                        pick = 0
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { pick = 0 }) { Text("Otkaži") } }
            ) { DatePicker(state = st) }
        }

        3 -> {
            val st = rememberTimePickerState(time.hour, time.minute, true)
            AlertDialog(
                onDismissRequest = { pick = 0 },
                containerColor = DialogBg,
                title = { Text("Vrijeme alarma") },
                text = { TimePicker(state = st) },
                confirmButton = {
                    TextButton(onClick = { time = LocalTime.of(st.hour, st.minute); pick = 0 }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { pick = 0 }) { Text("Otkaži") } }
            )
        }
    }
}

@Composable
private fun SegItem(text: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) color.copy(alpha = 0.55f) else Color.Transparent)
            .pressScale(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (selected) Color.White else TextMid, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun PickRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(onClick = onClick)
            .glass(RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextMid, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text("  ›", color = TextLow, fontSize = 18.sp)
    }
}

@Composable
private fun Stepper(label: String, value: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    Column(
        modifier.glass(RoundedCornerShape(18.dp)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = TextLow, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "−", color = TextHi, fontSize = 22.sp,
                modifier = Modifier.pressScale { onChange(value - 1) }.padding(horizontal = 10.dp, vertical = 4.dp)
            )
            Text(value.toString(), color = TextHi, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "+", color = TextHi, fontSize = 22.sp,
                modifier = Modifier.pressScale { onChange(value + 1) }.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
