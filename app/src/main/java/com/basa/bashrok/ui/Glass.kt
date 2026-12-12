package com.basa.bashrok.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val Bg = Color(0xFF07070D)
val Accents = listOf(
    Color(0xFF8A5CFF), // ljubičasta
    Color(0xFF3DD6F5), // cijan
    Color(0xFFFF5C9A), // roza
    Color(0xFF4ADE80), // zelena
    Color(0xFFFFB547), // narandžasta
    Color(0xFFFF6B5C), // crvena
)

fun accent(i: Int): Color = Accents[((i % Accents.size) + Accents.size) % Accents.size]

val TextHi = Color.White
val TextMid = Color(0xC0FFFFFF)
val TextLow = Color(0x80FFFFFF)
val Danger = Color(0xFFFF5C6C)
val DialogBg = Color(0xFF17172A)

@Composable
fun BashTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accents[0],
            onPrimary = Color.White,
            secondary = Accents[1],
            tertiary = Accents[2],
            background = Bg,
            surface = DialogBg,
            onSurface = Color.White,
            onBackground = Color.White,
        ),
        content = content
    )
}

/** Animirana pozadina sa mekim svjetlećim mrljama – preko nje staklo izgleda "živo". */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "bg")
    val a by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "a"
    )
    val b by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(23000, easing = LinearEasing), RepeatMode.Reverse),
        label = "b"
    )
    Box(Modifier.fillMaxSize().background(Bg)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun blob(cx: Float, cy: Float, r: Float, c: Color, alpha: Float) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(c.copy(alpha = alpha), c.copy(alpha = 0f)),
                        center = Offset(cx, cy), radius = r
                    ),
                    radius = r, center = Offset(cx, cy)
                )
            }
            blob(w * (0.10f + 0.35f * a), h * (0.10f + 0.12f * b), w * 0.85f, Accents[0], 0.55f)
            blob(w * (1.0f - 0.35f * b), h * (0.38f + 0.14f * a), w * 0.75f, Accents[1], 0.35f)
            blob(w * (0.25f + 0.45f * b), h * (0.88f - 0.12f * a), w * 0.90f, Accents[2], 0.40f)
        }
        content()
    }
}

/** Glassmorphism: prozirna ploča + svijetli rub. */
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(26.dp),
    tint: Color = Color.White,
    strength: Float = 1f,
    base: Color = Color.Transparent,
): Modifier = this
    .clip(shape)
    .background(base)
    .background(
        Brush.linearGradient(
            listOf(tint.copy(alpha = (0.17f * strength).coerceAtMost(1f)), tint.copy(alpha = (0.05f * strength).coerceAtMost(1f)))
        )
    )
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.20f))
        ),
        shape
    )

/** Klik s "opružnim" smanjenjem – kao na iOS-u. */
fun Modifier.pressScale(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 700f),
        label = "press"
    )
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun rememberNow(period: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(period) {
        while (true) {
            delay(period - System.currentTimeMillis() % period)
            now = System.currentTimeMillis()
        }
    }
    return now
}

@Composable
fun GlassButton(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    strength: Float = 1f,
    leading: String? = null,
    textColor: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .pressScale(onClick = onClick)
            .glass(RoundedCornerShape(18.dp), tint, strength)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leading != null) {
            Text(leading, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun GlassIcon(
    icon: ImageVector? = null,
    glyph: String? = null,
    size: Dp = 44.dp,
    tint: Color = Color.White,
    strength: Float = 1f,
    iconColor: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(size)
            .graphicsLayer { alpha = if (enabled) 1f else 0.35f }
            .pressScale(enabled, onClick)
            .glass(CircleShape, tint, strength),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) Icon(icon, null, tint = iconColor, modifier = Modifier.size(size * 0.48f))
        if (glyph != null) Text(glyph, color = iconColor, fontSize = (size.value * 0.42f).sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun GlassField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    style: TextStyle = TextStyle(fontSize = 16.sp),
    onDone: (() -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp),
        singleLine = singleLine,
        minLines = minLines,
        textStyle = style.copy(color = Color.White),
        cursorBrush = SolidColor(Accents[1]),
        keyboardOptions = if (onDone != null) KeyboardOptions(imeAction = ImeAction.Done) else KeyboardOptions.Default,
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, color = TextLow, style = style)
                inner()
            }
        }
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
        color = TextLow,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp
    )
}

@Composable
fun GlassChip(text: String, selected: Boolean, color: Color = Accents[0], onClick: () -> Unit) {
    Box(
        Modifier
            .pressScale(onClick = onClick)
            .glass(RoundedCornerShape(50), if (selected) color else Color.White, if (selected) 2.6f else 1f)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text,
            color = if (selected) Color.White else TextMid,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    diameter: Dp,
    stroke: Dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(1100), label = "ring")
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val tl = Offset(sw, sw)
            val arc = Size(this.size.width - sw * 2, this.size.height - sw * 2)
            drawArc(Color.White.copy(alpha = 0.09f), -90f, 360f, false, topLeft = tl, size = arc, style = Stroke(sw, cap = StrokeCap.Round))
            // sjaj
            drawArc(color.copy(alpha = 0.25f), -90f, 360f * anim, false, topLeft = tl, size = arc, style = Stroke(sw * 2.2f, cap = StrokeCap.Round))
            drawArc(
                Brush.linearGradient(listOf(color, Color.White.copy(alpha = 0.9f), color)),
                -90f, 360f * anim, false, topLeft = tl, size = arc, style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

@Composable
fun ProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(800), label = "bar")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(anim)
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)))
        )
    }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIcon(icon = Icons.AutoMirrored.Filled.ArrowBack, onClick = onBack)
        Text(
            title,
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
            color = TextHi,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), content = actions)
    }
}

@Composable
fun EmptyState(emoji: String, title: String, subtitle: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(110.dp).glass(CircleShape, Accents[0], 1.6f), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 50.sp)
        }
        Spacer(Modifier.height(22.dp))
        Text(title, color = TextHi, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = TextMid, fontSize = 15.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        GlassButton(action, tint = Accents[0], strength = 2.4f, leading = "＋", onClick = onAction)
        Spacer(Modifier.height(90.dp))
    }
}

/** Dvije crtice – "pauza" (nema je u osnovnim ikonama). */
@Composable
fun PauseGlyph(color: Color = Color.White, h: Dp = 16.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(h * 0.25f)) {
        Box(Modifier.width(h * 0.28f).height(h).clip(RoundedCornerShape(2.dp)).background(color))
        Box(Modifier.width(h * 0.28f).height(h).clip(RoundedCornerShape(2.dp)).background(color))
    }
}
