package com.practice.goaltracker.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.practice.goaltracker.R

/** Short coin sounds. Plays on the media volume, so a silenced phone stays quiet. */
class MoneySounds(context: Context) {

    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val coinId = pool.load(context, R.raw.coin_drop, 1)
    private val outId = pool.load(context, R.raw.money_out, 1)
    private val chingId = pool.load(context, R.raw.coin_ching, 1)

    fun coin() {
        if (CelebrationGate.active) return
        pool.play(coinId, 1f, 1f, 1, 0, 1f)
    }

    /** Register "cha-ching" once the last coin has landed. */
    fun ching() {
        if (CelebrationGate.active) return
        pool.play(chingId, 0.9f, 0.9f, 1, 0, 1f)
    }

    fun moneyOut() {
        pool.play(outId, 1f, 1f, 1, 0, 1f)
    }

    fun release() = pool.release()
}

@Composable
fun rememberMoneySounds(): MoneySounds {
    val context = LocalContext.current.applicationContext
    val sounds = remember { MoneySounds(context) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    return sounds
}

/**
 * True while a milestone celebration is on screen. Its own sound plays then, so the coin sounds
 * of the jar stay quiet (the coins still drop, without sound).
 */
object CelebrationGate {
    @Volatile
    var active: Boolean = false
}
