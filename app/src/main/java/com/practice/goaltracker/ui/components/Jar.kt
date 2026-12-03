package com.practice.goaltracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoldCoinColors
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlin.math.max
import kotlin.math.roundToInt

/** Ready-made jar sizes: the row jar on Home and the big jar on Detail. */
object JarDefaults {
    val SmallWidth = 40.dp
    val SmallBodyHeight = 44.dp
    val LargeWidth = 132.dp
    val LargeBodyHeight = 168.dp
}

/**
 * A glass jar filled with gold coins up to [fill] (0f..1f).
 * [expected] draws the dashed "where you should be today" line, also 0f..1f.
 * Everything is drawn on one Canvas, so there are no image files.
 */
@Composable
fun Jar(
    fill: Float,
    tint: JarTintKey,
    modifier: Modifier = Modifier,
    width: Dp = JarDefaults.SmallWidth,
    bodyHeight: Dp = JarDefaults.SmallBodyHeight,
    expected: Float? = null,
) {
    JarCanvas(
        fill = { fill },
        tint = tint,
        modifier = modifier,
        width = width,
        bodyHeight = bodyHeight,
        expected = expected,
    )
}

/**
 * The jar itself. [fill], [dropProgress] and [dropFromFill] are lambdas so an animation can feed
 * them without recomposing: they are read inside the draw block, so only drawing re-runs.
 * [dropProgress] runs 0..1 for a falling coin; 1 or more means no coin.
 */
@Composable
internal fun JarCanvas(
    fill: () -> Float,
    tint: JarTintKey,
    modifier: Modifier = Modifier,
    width: Dp = JarDefaults.SmallWidth,
    bodyHeight: Dp = JarDefaults.SmallBodyHeight,
    expected: Float? = null,
    dropProgress: () -> Float = { 1f },
    dropFromFill: () -> Float = { 0f },
    coinCount: () -> Int = { 1 },
    coinsLeaving: () -> Boolean = { false },
) {
    val colors = GoalTheme.colors
    val jarTint = colors.tint(tint)
    val gold = colors.gold
    val lineColor = MaterialTheme.colorScheme.onBackground
    val isDark = colors.isDark
    val coinCache = remember { CoinCache() }

    val w = width.value
    val bodyH = bodyHeight.value
    val lidH = max(4f, (w * 0.13f).toInt().toFloat())
    val neckH = max(2f, (w * 0.06f).toInt().toFloat())
    val totalH = lidH + neckH + bodyH

    Canvas(modifier.size(width, totalH.dp)) {
        val d = density
        scale(d, d, pivot = Offset.Zero) {
            drawJar(
                w = w,
                bodyH = bodyH,
                lidH = lidH,
                neckH = neckH,
                fill = fill().coerceIn(0f, 1f),
                dropProgress = dropProgress(),
                dropFromFill = dropFromFill().coerceIn(0f, 1f),
                coinCount = coinCount(),
                leaving = coinsLeaving(),
                expected = expected?.coerceIn(0f, 1f),
                ink = jarTint.ink,
                // Dark mode: glass stays dark and tinted, a white wash would turn it grey.
                glass = if (isDark) lerp(jarTint.background, jarTint.ink, 0.26f) else lerp(jarTint.background, Color.White, 0.45f),
                neckGlass = if (isDark) lerp(jarTint.background, jarTint.ink, 0.32f) else lerp(jarTint.background, Color.White, 0.40f),
                line = lineColor,
                gold = gold,
                coinCache = coinCache,
            )
        }
    }
}


/** The coin pictures, one per size, shared by every jar so they are drawn once. */
private object CoinPictures {
    private data class Key(val w: Float, val h: Float, val t: Float, val d: Float, val colors: GoldCoinColors)

    private val map = HashMap<Key, androidx.compose.ui.graphics.ImageBitmap>()

    fun get(w: Float, h: Float, t: Float, d: Float, g: GoldCoinColors): androidx.compose.ui.graphics.ImageBitmap {
        val key = Key(w, h, t, d, g)
        map[key]?.let { return it }
        val wPx = kotlin.math.ceil((w + 2 * COIN_PAD) * d).toInt().coerceAtLeast(1)
        val hPx = kotlin.math.ceil((h + t + 1f + 2 * COIN_PAD) * d).toInt().coerceAtLeast(1)
        val bitmap = androidx.compose.ui.graphics.ImageBitmap(wPx, hPx)
        val canvas = androidx.compose.ui.graphics.Canvas(bitmap)
        androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(
            androidx.compose.ui.unit.Density(d),
            androidx.compose.ui.unit.LayoutDirection.Ltr,
            canvas,
            Size(wPx.toFloat(), hPx.toFloat()),
        ) {
            scale(d, d, pivot = Offset.Zero) { drawCoin(COIN_PAD, COIN_PAD + t, w, h, t, g) }
        }
        if (map.size > 24) map.clear()
        map[key] = bitmap
        return bitmap
    }
}

/** Remembers the last picture a jar used, so the shared lookup runs only when the size changes. */
internal class CoinCache {
    var w = 0f
    var h = 0f
    var t = 0f
    var d = 0f
    var colors: GoldCoinColors? = null
    var image: androidx.compose.ui.graphics.ImageBitmap? = null
}

private const val COIN_PAD = 2f

private fun DrawScope.drawCoinFast(cache: CoinCache, x: Float, top: Float, w: Float, h: Float, t: Float, g: GoldCoinColors, alpha: Float = 1f) {
    val d = density
    if (cache.image == null || cache.w != w || cache.h != h || cache.t != t || cache.d != d || cache.colors !== g) {
        cache.image = CoinPictures.get(w, h, t, d, g)
        cache.w = w
        cache.h = h
        cache.t = t
        cache.d = d
        cache.colors = g
    }
    val image = cache.image ?: return
    // The scope is scaled to dp; undo that so the picture lands on whole device pixels.
    scale(1f / d, 1f / d, pivot = Offset.Zero) {
        drawImage(image, Offset((x - COIN_PAD) * d, (top - t - COIN_PAD) * d), alpha = alpha)
    }
}

// Everything below is in dp units: the Canvas is scaled by density before calling it.

private fun DrawScope.drawJar(
    w: Float,
    bodyH: Float,
    lidH: Float,
    neckH: Float,
    fill: Float,
    dropProgress: Float,
    dropFromFill: Float,
    coinCount: Int,
    leaving: Boolean,
    expected: Float?,
    ink: Color,
    glass: Color,
    neckGlass: Color,
    line: Color,
    gold: GoldCoinColors,
    coinCache: CoinCache,
) {
    val mini = w < 30f
    val bw = if (mini) 1.5f else 2f

    // Neck: glass between two ink walls
    val neckW = (w * 0.56f).toInt().toFloat()
    val neckX = (w - neckW) / 2f
    drawRect(neckGlass, Offset(neckX, lidH), Size(neckW, neckH))
    drawRect(ink, Offset(neckX, lidH), Size(bw, neckH))
    drawRect(ink, Offset(neckX + neckW - bw, lidH), Size(bw, neckH))

    // Body: glass, coins, target line, shine, then the outline on top
    val bodyTop = lidH + neckH
    val r = (w * 0.24f).toInt().toFloat()
    val rTop = (r * 0.7f).toInt().toFloat()
    val bodyPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = 0f, top = bodyTop, right = w, bottom = bodyTop + bodyH,
                topLeftCornerRadius = CornerRadius(rTop),
                topRightCornerRadius = CornerRadius(rTop),
                bottomRightCornerRadius = CornerRadius(r),
                bottomLeftCornerRadius = CornerRadius(r),
            ),
        )
    }
    drawPath(bodyPath, glass)

    val iw = w - 2 * bw
    val ih = bodyH - 2 * bw
    clipPath(bodyPath) {
        translate(bw, bodyTop + bw) {
            drawCoins(iw, ih, fill, gold, coinCache)

            if (expected != null) {
                val y = ih * (1f - expected) - 0.75f
                drawLine(
                    color = line.copy(alpha = 0.6f),
                    start = Offset(0f, y),
                    end = Offset(iw, y),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.5f, 3f)),
                )
            }

            if (!mini) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.5f),
                    topLeft = Offset(iw * 0.13f, ih * 0.10f),
                    size = Size(iw * 0.06f, ih * 0.50f),
                    cornerRadius = CornerRadius(4f),
                )
            }
        }
    }

    // Outline, drawn inside the edge so it matches a CSS border
    val outline = Path().apply {
        addRoundRect(
            RoundRect(
                left = bw / 2, top = bodyTop + bw / 2, right = w - bw / 2, bottom = bodyTop + bodyH - bw / 2,
                topLeftCornerRadius = CornerRadius(max(0f, rTop - bw / 2)),
                topRightCornerRadius = CornerRadius(max(0f, rTop - bw / 2)),
                bottomRightCornerRadius = CornerRadius(max(0f, r - bw / 2)),
                bottomLeftCornerRadius = CornerRadius(max(0f, r - bw / 2)),
            ),
        )
    }
    drawPath(outline, ink, style = Stroke(width = bw))

    // Falling coin goes in before the lid, so it drops in from behind it
    if (dropProgress < 1f) {
        val span = 1f + COIN_GAP * (coinCount - 1)
        for (k in 0 until coinCount) {
            val q = dropProgress * span - COIN_GAP * k
            if (q <= 0f || q >= 1f) continue
            val shift = ((k * 37) % 5 - 2) * iw * 0.07f
            drawFallingCoin(w, bodyTop + bw, iw, ih, dropFromFill, q, gold, coinCache, leaving, shift)
        }
    }

    // Lid
    val lidW = (w * 0.66f).toInt().toFloat()
    val lidR = if (mini) 3f else 5f
    drawRoundRect(
        color = ink,
        topLeft = Offset((w - lidW) / 2f, 0f),
        size = Size(lidW, lidH),
        cornerRadius = CornerRadius(lidR),
    )
}

/**
 * One coin falling into the jar. [q] runs 0..1: the first half is the fall (speeding up,
 * landing on top of the pile that was there at [fromFill]), the second half it settles and fades
 * while the fill rises over it.
 */
private fun DrawScope.drawFallingCoin(
    w: Float,
    interiorTop: Float,
    iw: Float,
    ih: Float,
    fromFill: Float,
    q: Float,
    gold: GoldCoinColors,
    cache: CoinCache,
    leaving: Boolean = false,
    xShift: Float = 0f,
) {
    val cw = max(10f, iw * 0.34f)
    val ch = cw * 0.40f
    val t = max(1.5f, ch * 0.32f)
    val x = (w - cw) / 2f + xShift
    val landTop = interiorTop + (ih * (1f - fromFill) - ch).coerceIn(0f, max(0f, ih - ch))
    val startTop = -(ch + t) - 2f
    val top: Float
    val alpha: Float
    if (leaving) {
        // Money out: the coin lifts off the pile, speeds up and leaves through the lid.
        top = landTop + (startTop - landTop) * q * q
        alpha = 1f - ((q - 0.6f) / 0.4f).coerceIn(0f, 1f)
    } else if (q < FALL_PART) {
        val u = q / FALL_PART
        top = startTop + (landTop - startTop) * u * u
        alpha = 1f
    } else {
        val s = (q - FALL_PART) / (1f - FALL_PART)
        top = landTop + ch * 0.3f * s
        alpha = 1f - ((s - 0.1f) / 0.8f).coerceIn(0f, 1f)
    }
    if (alpha > 0f) drawCoinFast(cache, x, top, cw, ch, t, gold, alpha)
}

/** Share of the drop animation spent falling; the rest is settling. */
internal const val FALL_PART = 0.5f

/** Delay between coins, as a share of one coin's drop, when several coins fall. */
internal const val COIN_GAP = 0.22f

/**
 * Loose coins in rows, each row offset from the one below. The pile is counted in whole coins:
 * the jar holds [capacity] coins when full, and any saved amount above zero shows at least one
 * coin, so a small deposit always makes the pile visibly bigger.
 */
private fun DrawScope.drawCoins(iw: Float, ih: Float, fill: Float, gold: GoldCoinColors, cache: CoinCache) {
    if (fill <= 0f) return
    val cw = max(10f, iw * 0.34f)
    val ch = cw * 0.40f
    val t = max(1.5f, ch * 0.32f)
    val step = ch * 0.55f + t * 0.6f
    val rowsFull = max(1, ((ih - ch - t) / step).toInt() + 1)
    val columns = (iw / cw).toInt() + 2

    // All places a coin can sit, bottom row first, left to right.
    val xs = ArrayList<Float>()
    val ys = ArrayList<Float>()
    for (r in 0 until rowsFull) {
        val off = (if (r % 2 == 1) cw * 0.5f else 0f) - cw * 0.3f
        for (c in 0 until columns) {
            val x = off + c * cw * 0.86f + ((c * 5 + r * 11) % 7 - 3) * cw * 0.03f
            if (x > iw - cw * 0.3f) continue
            xs.add(x)
            ys.add(r * step + ((c * 7 + r * 3) % 5 - 2) * ch * 0.06f)
        }
    }
    val capacity = xs.size
    val count = kotlin.math.ceil(fill.coerceIn(0f, 1f) * capacity).toInt().coerceIn(1, capacity)
    for (i in 0 until count) {
        drawCoinFast(cache, xs[i], ih - ys[i] - ch, cw, ch, t, gold)
    }
}

/**
 * One coin lying slightly tilted toward us: a striped rim ellipse underneath,
 * a shaded face ellipse raised by the rim thickness [t], and a thin inner ring.
 * [top] is where the rim ellipse starts, measured from the top of the jar interior.
 */
internal fun DrawScope.drawCoin(x: Float, top: Float, w: Float, h: Float, t: Float, g: GoldCoinColors) {
    // Soft contact shadow under the rim
    drawOval(g.drop, Offset(x, top + 1f), Size(w, h))

    // Rim, with fine vertical stripes on bigger coins
    val rimTop = top
    val rim = Path().apply { addOval(androidx.compose.ui.geometry.Rect(x, rimTop, x + w, rimTop + h)) }
    if (w >= 20f) {
        val stripe = max(1, (w / 26f).roundToInt()).toFloat()
        clipPath(rim) {
            drawRect(g.rim, Offset(x, rimTop), Size(w, h))
            var sx = x
            while (sx < x + w) {
                drawRect(g.shadow, Offset(sx, rimTop), Size(stripe, h))
                sx += stripe * 2
            }
        }
    } else {
        drawOval(lerp(g.shadow, g.rim, 0.5f), Offset(x, rimTop), Size(w, h))
    }

    // Face
    val faceTop = top - t
    val cx = x + w / 2f
    val cy = faceTop + h / 2f
    // CSS 135deg gradient: runs corner to corner through the centre
    val half = (w + h) * 0.7071f / 2f * 0.7071f
    val brush = Brush.linearGradient(
        0f to g.highlight,
        0.38f to g.light,
        0.70f to g.mid,
        1f to g.deep,
        start = Offset(cx - half, cy - half),
        end = Offset(cx + half, cy + half),
    )
    drawOval(brush, Offset(x, faceTop), Size(w, h))
    drawOval(g.edge, Offset(x + 0.5f, faceTop + 0.5f), Size(w - 1f, h - 1f), style = Stroke(1f))

    // Inner ring with a faint light edge along its top
    if (w >= 16f) {
        val rx = x + w * 0.14f
        val ry = faceTop + h * 0.16f
        val rw = w * 0.72f
        val rh = h * 0.68f
        drawOval(g.edge.copy(alpha = 0.55f), Offset(rx, ry), Size(rw, rh), style = Stroke(1f))
        drawArc(
            color = g.highlight.copy(alpha = 0.7f),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(rx + 1f, ry + 1f),
            size = Size(rw - 2f, rh - 2f),
            style = Stroke(1f),
        )
    }
}
