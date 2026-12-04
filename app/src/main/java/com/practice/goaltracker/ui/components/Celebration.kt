package com.practice.goaltracker.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.practice.goaltracker.R
import com.practice.goaltracker.milestones.Celebration
import com.practice.goaltracker.milestones.CelebrationBadge
import com.practice.goaltracker.milestones.CelebrationEffect
import com.practice.goaltracker.milestones.CelebrationSound
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.JarTintKey
import com.practice.goaltracker.ui.theme.MoneyColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Confetti colours: the jar tints, gold and the brand green, so it feels part of the app. */
private val ConfettiColors = listOf(
    Color(0xFF7FAE8F), Color(0xFF7FB2D6), Color(0xFFD9B77A), Color(0xFFE3A0A6),
    Color(0xFFE2B13C), Color(0xFF1F5F4A), Color(0xFFF2D27A),
)
private val Gold = Color(0xFFE2B13C)
private val GoldDark = Color(0xFFB9851C)
private val GoldLight = Color(0xFFF2D27A)

/**
 * The milestone popup: the same small card as the other popups, with confetti flying over it.
 * The card appears a moment after the confetti starts, with a haptic tap.
 */
@Composable
fun CelebrationDialog(celebration: Celebration, onDismiss: () -> Unit) {
    val colors = GoalTheme.colors
    val accent = MoneyColors.signalGreen(colors.isDark)
    val haptics = LocalHapticFeedback.current
    val appear = remember(celebration.key) { Animatable(0f) }
    val pop = remember(celebration.key) { Animatable(0.6f) }
    LaunchedEffect(celebration.key) {
        delay(220)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        launch { appear.animateTo(1f, tween(220)) }
        pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
    }

    // Drawn on top of the app itself (not in a separate dialog window), so the confetti can use
    // the whole screen. Back closes it; taps on the dimmed area do nothing.
    val scrim = remember(celebration.key) { Animatable(0f) }
    LaunchedEffect(celebration.key) { scrim.animateTo(1f, tween(250)) }
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    run {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f * scrim.value))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .padding(horizontal = 32.dp)
                    .widthIn(max = 300.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = appear.value
                        val s = 0.86f + 0.14f * appear.value
                        scaleX = s
                        scaleY = s
                        translationY = (1f - appear.value) * 40f
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.card)
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(76.dp)
                        .graphicsLayer {
                            scaleX = pop.value
                            scaleY = pop.value
                        },
                    contentAlignment = Alignment.Center,
                ) { CelebrationBadgeView(celebration, accent) }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = celebration.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = celebration.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mute,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = celebration.button, style = MaterialTheme.typography.titleSmall, color = Color.White)
                }
            }
            ConfettiLayer(celebration.key, celebration.effect, Modifier.fillMaxSize())
        }
    }
}

/** The round badge: a ring with the percent, a coin stack, a small jar, or a full gold jar. */
@Composable
private fun CelebrationBadgeView(c: Celebration, accent: Color) {
    val colors = GoalTheme.colors
    when (c.badge) {
        CelebrationBadge.Ring -> Box(contentAlignment = Alignment.Center) {
            val track = colors.key
            Canvas(Modifier.size(76.dp)) {
                val w = 7.dp.toPx()
                val inset = w / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
                drawArc(accent, -90f, 360f * c.ring, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round))
            }
            Text(
                text = "${(c.ring * 100).toInt()}%",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        CelebrationBadge.Coins -> CoinStack(coins = 4, height = 64.dp, modifier = Modifier.size(76.dp))
        CelebrationBadge.Jar, CelebrationBadge.Reached -> {
            val tint = runCatching { JarTintKey.valueOf(c.tint) }.getOrDefault(JarTintKey.Sage)
            Jar(
                fill = if (c.badge == CelebrationBadge.Reached) 1f else c.ring,
                tint = tint,
                width = 48.dp,
                bodyHeight = 52.dp,
            )
        }
    }
}

private class Piece(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val kind: Int,
    val color: Color,
    val w: Float,
    val h: Float,
    var angle: Float,
    val spin: Float,
    var sway: Float,
    val delay: Int = 0,
    var life: Int = 0,
)

private const val RECT = 0
private const val DOT = 1
private const val STAR = 2
private const val COIN = 3

/** Confetti drawn on one Canvas, stepped once per frame until every piece has left the screen. */
@Composable
private fun ConfettiLayer(key: String, effect: CelebrationEffect, modifier: Modifier) {
    val sizeState = remember { mutableStateOf(IntSize.Zero) }
    var frame by remember { mutableIntStateOf(0) }
    val pieces = remember(key) { ArrayList<Piece>() }
    val density = androidx.compose.ui.platform.LocalDensity.current.density

    // Keyed only on the celebration. It was also keyed on the size before: the screen size
    // changes a few times while the sheet and keyboard close, and every change restarted this
    // effect, which then stopped at once, so the confetti froze at its start point unseen.
    LaunchedEffect(key) {
        val start = androidx.compose.runtime.snapshotFlow { sizeState.value }
            .first { it != IntSize.Zero }
        pieces.clear()
        spawn(pieces, effect, start.width.toFloat(), start.height.toFloat(), density)
        // Physics steps at 60 per second whatever the screen's refresh rate (60, 90 or 120 Hz).
        var last = 0L
        var pending = 0f
        while (pieces.isNotEmpty()) {
            val now = withFrameNanos { it }
            if (last != 0L) pending = (pending + (now - last) / 1_000_000f).coerceAtMost(100f)
            last = now
            while (pending >= 16.6f) {
                step(pieces, sizeState.value.height.toFloat(), density)
                pending -= 16.6f
            }
            frame++
        }
    }

    Canvas(modifier.onSizeChanged { sizeState.value = it }) {
        if (frame < 0) return@Canvas // reading frame redraws the canvas each step
        for (p in pieces) {
            if (p.life < p.delay) continue
            when (p.kind) {
                DOT -> drawCircle(p.color, p.w * 0.45f, Offset(p.x, p.y))
                COIN -> {
                    val sx = abs(cos(p.angle)) * p.w + 1f
                    drawOval(GoldDark, Offset(p.x - sx, p.y - p.w + 2f), Size(sx * 2, p.w * 2))
                    drawOval(Gold, Offset(p.x - sx, p.y - p.w), Size(sx * 2, p.w * 2))
                }
                STAR -> {
                    val t = (p.life - p.delay) / 150f
                    val k = p.w * sin(PI.toFloat() * minOf(t * 1.3f, 1f)) * (0.75f + 0.25f * sin(p.life * 0.3f))
                    if (k > 0f) {
                        val path = Path()
                        for (j in 0 until 4) {
                            val a = j * PI.toFloat() / 2f
                            val b = a + PI.toFloat() / 4f
                            val ox = p.x + cos(a) * k
                            val oy = p.y + sin(a) * k
                            if (j == 0) path.moveTo(ox, oy) else path.lineTo(ox, oy)
                            path.lineTo(p.x + cos(b) * k * 0.28f, p.y + sin(b) * k * 0.28f)
                        }
                        path.close()
                        drawPath(path, p.color, alpha = (1f - t * 0.6f).coerceIn(0f, 1f))
                    }
                }
                else -> translate(p.x, p.y) {
                    rotate(Math.toDegrees(p.angle.toDouble()).toFloat(), pivot = Offset.Zero) {
                        scale(1f, cos(p.sway * 3f), pivot = Offset.Zero) {
                            drawRect(p.color, Offset(-p.w / 2f, -p.h / 2f), Size(p.w, p.h))
                        }
                    }
                }
            }
        }
    }
}

private fun r(a: Float, b: Float) = a + Random.nextFloat() * (b - a)

private fun piece(x: Float, y: Float, vx: Float, vy: Float, kind: Int, d: Float, delay: Int = 0, color: Color? = null) = Piece(
    x = x, y = y, vx = vx, vy = vy, kind = kind,
    color = color ?: ConfettiColors.random(),
    w = r(5f, 9f) * d, h = r(8f, 14f) * d,
    angle = r(0f, 6.3f), spin = r(-0.25f, 0.25f), sway = r(0f, 6.3f), delay = delay,
)

private fun bitKind() = if (Random.nextFloat() < 0.25f) DOT else RECT

private fun spawn(list: MutableList<Piece>, effect: CelebrationEffect, w: Float, h: Float, d: Float) {
    fun burst() {
        repeat(90) {
            val a = r(-PI.toFloat() * 0.95f, -PI.toFloat() * 0.05f)
            val s = r(5f, 11f) * d
            list += piece(w / 2f, h * 0.42f, cos(a) * s, sin(a) * s, bitKind(), d)
        }
    }
    fun cannons() {
        for (side in 0..1) repeat(85) {
            val a = if (side == 1) r(-2.35f, -1.75f) else r(-1.4f, -0.8f)
            val s = r(9f, 17f) * d
            list += piece(if (side == 1) w else 0f, h * 0.9f, cos(a) * s, sin(a) * s, bitKind(), d)
        }
    }
    when (effect) {
        CelebrationEffect.Burst -> burst()
        CelebrationEffect.Cannons -> cannons()
        CelebrationEffect.Sparkles -> {
            repeat(46) {
                val a = r(0f, 6.3f)
                val dist = r(10f, 40f) * d
                val sp = r(0.8f, 2.6f) * d
                list += Piece(
                    x = w / 2f + cos(a) * dist, y = h * 0.42f + sin(a) * dist,
                    vx = cos(a) * sp, vy = sin(a) * sp - 0.4f * d,
                    kind = STAR, color = if (Random.nextFloat() < 0.7f) Gold else GoldLight,
                    w = r(5f, 11f) * d, h = 0f, angle = 0f, spin = 0f, sway = r(0f, 6.3f),
                    delay = r(0f, 30f).toInt(),
                )
            }
            burst()
        }
        CelebrationEffect.Coins -> {
            repeat(70) {
                list += Piece(
                    x = r(10f * d, w - 10f * d), y = -r(10f * d, h * 0.35f), vx = r(-0.4f, 0.4f) * d, vy = r(4f, 7f) * d,
                    kind = COIN, color = Gold, w = r(11f, 16f) * d, h = 0f,
                    angle = r(0f, 6.3f), spin = r(0.08f, 0.2f), sway = 0f,
                )
            }
            cannons()
        }
    }
}

private fun step(list: MutableList<Piece>, h: Float, d: Float) {
    val it = list.iterator()
    while (it.hasNext()) {
        val p = it.next()
        p.life++
        if (p.life < p.delay) continue
        p.angle += p.spin
        p.sway += 0.05f
        when (p.kind) {
            STAR -> {
                p.x += p.vx; p.y += p.vy; p.vx *= 0.985f; p.vy *= 0.985f
                if (p.life - p.delay > 150) it.remove()
                continue
            }
            COIN -> {
                p.vy += 0.06f * d; p.y += p.vy; p.x += p.vx
            }
            else -> {
                p.vy += 0.28f * d; p.vx *= 0.985f; p.vy *= 0.985f
                p.x += p.vx + sin(p.sway) * 0.5f * d; p.y += p.vy
            }
        }
        if (p.life > 520 || p.y > h + 60f * d) it.remove()
    }
}

/** False when the phone's animations are switched off (Accessibility / Developer options). */
@Composable
private fun rememberAnimationsOn(): Boolean {
    val context = LocalContext.current
    return remember {
        runCatching {
            android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }
}

/** The three short marimba sounds. Silent when the phone is on silent or vibrate. */
class CelebrationSounds(context: Context) {
    private val appContext = context.applicationContext
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val small = pool.load(appContext, R.raw.milestone_small, 1)
    private val progress = pool.load(appContext, R.raw.milestone_progress, 1)
    private val done = pool.load(appContext, R.raw.milestone_done, 1)

    fun play(sound: CelebrationSound) {
        val audio = appContext.getSystemService(AudioManager::class.java)
        if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val id = when (sound) {
            CelebrationSound.Small -> small
            CelebrationSound.Progress -> progress
            CelebrationSound.Done -> done
        }
        pool.play(id, 0.9f, 0.9f, 1, 0, 1f)
    }

    fun release() = pool.release()
}

@Composable
fun rememberCelebrationSounds(): CelebrationSounds {
    val context = LocalContext.current.applicationContext
    val sounds = remember { CelebrationSounds(context) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    return sounds
}
