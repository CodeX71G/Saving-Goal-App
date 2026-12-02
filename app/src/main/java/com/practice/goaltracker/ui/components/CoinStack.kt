package com.practice.goaltracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.practice.goaltracker.ui.theme.GoalTheme
import kotlin.math.max
import kotlin.math.min

/** Most coins one stack can hold at the default height. The Insights tallest month uses all of them. */
const val CoinStackMaxCoins = 17

/** Small left/right wobble of each coin, as a share of the coin width, so the stack looks hand-piled. */
private val Wobble = floatArrayOf(-1.8f, 0f, 1.8f, -0.9f, 0.9f)

/**
 * A pile of [coins] gold coins standing on the bottom edge, centred in the available width.
 * Uses the same coin drawing as the Jar, so the gold matches.
 */
@Composable
fun CoinStack(
    coins: Int,
    modifier: Modifier = Modifier,
    height: Dp = 110.dp,
) {
    val gold = GoalTheme.colors.gold
    Canvas(modifier.fillMaxWidth().height(height)) {
        val d = density
        scale(d, d, pivot = Offset.Zero) {
            val widthDp = size.width / d
            val heightDp = size.height / d
            val cw = min(34f, widthDp * 0.72f)
            val ch = cw * 0.4f
            val t = max(1.5f, ch * 0.32f)
            val step = ch * 0.4f
            val fit = ((heightDp - ch - t) / step).toInt() + 1
            val count = min(coins, fit)
            for (i in 0 until count) {
                val x = (widthDp - cw) / 2f + Wobble[i % Wobble.size] * cw / 34f
                val top = heightDp - i * step - ch
                drawCoin(x, top, cw, ch, t, gold)
            }
        }
    }
}
