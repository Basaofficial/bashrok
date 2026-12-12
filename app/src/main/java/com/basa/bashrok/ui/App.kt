package com.basa.bashrok.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.basa.bashrok.data.Store
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface Screen {
    data object Home : Screen
    data class CountdownDetail(val id: Long) : Screen
    data class CountdownEdit(val id: Long?) : Screen
    data class NoteEdit(val id: Long) : Screen
    data class Draw(val noteId: Long) : Screen
    data class ViewImage(val noteId: Long, val attId: Long) : Screen
}

@Composable
fun BashRokApp(openCountdown: MutableState<Long?>) {
    val ctx = LocalContext.current
    val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    var forward by remember { mutableStateOf(true) }
    fun push(s: Screen) { forward = true; stack.add(s) }
    fun pop() {
        if (stack.size <= 1) return
        forward = false
        val top = stack.removeAt(stack.lastIndex)
        if (top is Screen.NoteEdit) Store.deleteNoteIfEmpty(top.id)
    }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // otvoreno iz notifikacije
    val pending = openCountdown.value
    LaunchedEffect(pending) {
        if (pending != null) {
            tab = 0
            if (Store.countdowns.any { it.id == pending }) push(Screen.CountdownDetail(pending))
            openCountdown.value = null
        }
    }

    BackHandler(enabled = stack.size > 1) { pop() }

    BashTheme {
        GlassBackground {
            AnimatedContent(
                targetState = stack.last(),
                transitionSpec = {
                    if (forward) {
                        (slideInHorizontally(tween(320)) { it / 5 } + fadeIn(tween(320))) togetherWith
                                (slideOutHorizontally(tween(320)) { -it / 8 } + fadeOut(tween(220)))
                    } else {
                        (slideInHorizontally(tween(320)) { -it / 8 } + fadeIn(tween(320))) togetherWith
                                (slideOutHorizontally(tween(320)) { it / 5 } + fadeOut(tween(220)))
                    }
                },
                label = "nav"
            ) { s ->
                when (s) {
                    Screen.Home -> HomeScreen(
                        tab = tab,
                        onTab = { tab = it },
                        onOpenCountdown = { push(Screen.CountdownDetail(it)) },
                        onAddCountdown = { push(Screen.CountdownEdit(null)) },
                        onOpenNote = { push(Screen.NoteEdit(it)) },
                        onAddNote = {
                            val n = Store.createNote((Store.notes.size) % Accents.size)
                            push(Screen.NoteEdit(n.id))
                        }
                    )

                    is Screen.CountdownDetail -> CountdownDetail(s.id, onBack = { pop() }, onEdit = { push(Screen.CountdownEdit(it)) })
                    is Screen.CountdownEdit -> CountdownEdit(s.id, onClose = { pop() })
                    is Screen.NoteEdit -> NoteEditor(
                        s.id,
                        onBack = { pop() },
                        onDraw = { push(Screen.Draw(s.id)) },
                        onViewImage = { push(Screen.ViewImage(s.id, it)) }
                    )

                    is Screen.Draw -> DrawScreen(s.noteId, onClose = { pop() })
                    is Screen.ViewImage -> ImageViewer(s.noteId, s.attId, onBack = { pop() })
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    tab: Int,
    onTab: (Int) -> Unit,
    onOpenCountdown: (Long) -> Unit,
    onAddCountdown: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onAddNote: () -> Unit,
) {
    val now = rememberNow(1000)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header(tab, now)
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.97f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 1.02f))
                },
                label = "tab"
            ) { t ->
                if (t == 0) CountdownList(now, onOpenCountdown, onAddCountdown)
                else NotesList(onOpenNote, onAddNote)
            }
        }
        BottomBar(
            tab, onTab,
            onAdd = { if (tab == 0) onAddCountdown() else onAddNote() },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

private val HEADER_DATE = DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.forLanguageTag("bs"))

@Composable
private fun Header(tab: Int, now: Long) {
    val active = Store.countdowns.count { it.endMillis > now }
    val expired = Store.countdowns.size - active
    val openNotes = Store.notes.count { !it.done }
    Column(Modifier.statusBarsPadding().padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 10.dp)) {
        Text(
            LocalDate.now().format(HEADER_DATE).uppercase(),
            color = TextLow, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp
        )
        Text(
            if (tab == 0) "Rokovi" else "Bilješke",
            color = TextHi, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold
        )
        Text(
            if (tab == 0) {
                if (Store.countdowns.isEmpty()) "Ništa ne odbrojava" else "$active aktivno" + if (expired > 0) " · $expired isteklo" else ""
            } else {
                "$openNotes otvoreno · ${Store.notes.size - openNotes} završeno"
            },
            color = TextMid, fontSize = 14.sp
        )
    }
}

@Composable
private fun BottomBar(tab: Int, onTab: (Int) -> Unit, onAdd: () -> Unit, modifier: Modifier) {
    Row(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 14.dp)
            .glass(RoundedCornerShape(34.dp), strength = 1.2f, base = Color(0xB30E0E18))
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TabItem("⏳", "Rokovi", tab == 0) { onTab(0) }
        Box(
            Modifier
                .padding(horizontal = 8.dp)
                .size(56.dp)
                .pressScale(onClick = onAdd)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Accents[0], Accents[2]))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
        TabItem("📝", "Bilješke", tab == 1) { onTab(1) }
    }
}

@Composable
private fun TabItem(emoji: String, label: String, selected: Boolean, onClick: () -> Unit) {
    val a by animateFloatAsState(if (selected) 1f else 0f, tween(250), label = "tab")
    Row(
        Modifier
            .pressScale(onClick = onClick)
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White.copy(alpha = 0.14f * a))
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 17.sp)
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = Color.White.copy(alpha = 0.55f + 0.45f * a),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 15.sp
        )
    }
}
