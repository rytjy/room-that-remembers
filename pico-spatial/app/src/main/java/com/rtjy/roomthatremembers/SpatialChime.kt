package com.rtjy.roomthatremembers

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SpatialChime {
    fun play(x: Float, gain: Float = 0.5f) {
        Log.i("RTM_AUDIO", "chime pan=" + x.coerceIn(-1f, 1f) + " gain=" + gain)
        Thread {
            val sr = 44100
            val n = (sr * 1.1).toInt()
            val buf = ShortArray(n * 2)
            val pan = x.coerceIn(-1f, 1f)
            val left = (1f - pan) / 2f
            val right = (1f + pan) / 2f
            for (i in 0 until n) {
                val t = i.toDouble() / sr
                val env = exp(-3.0 * t) * (1.0 - exp(-60.0 * t))
                val s = (sin(2 * PI * 880 * t) * 0.6 + sin(2 * PI * 1320 * t) * 0.25 + sin(2 * PI * 1760 * t) * 0.1) * env * gain
                buf[i * 2] = (s * left * 32767).toInt().coerceIn(-32768, 32767).toShort()
                buf[i * 2 + 1] = (s * right * 32767).toInt().coerceIn(-32768, 32767).toShort()
            }
            val track = AudioTrack(
                AudioManager.STREAM_MUSIC, sr,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
                buf.size * 2,
                AudioTrack.MODE_STATIC
            )
            try {
                track.write(buf, 0, buf.size)
                track.play()
                Log.i("RTM_AUDIO", "playing pan=" + pan)
                Thread.sleep(1200)
            } catch (t: Throwable) {
                Log.e("RTM_AUDIO", "fail", t)
            } finally {
                runCatching { track.stop() }
                track.release()
            }
        }.start()
    }
}
