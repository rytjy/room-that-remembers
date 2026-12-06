package com.rtjy.roomthatremembers.content

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.windows.Subwindow
import com.pico.spatial.ui.design.windows.SubwindowPlacement
import com.pico.spatial.ui.foundation.geometry.DpOffset3D
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private val amber = Color(0xFFFFC46B)
private val dark = Color(0xFF15120F)
private val muted = Color(0xFF9C948B)

private data class RoomMemory(
    val place: String,
    val date: String,
    val line: String,
    val note: String,
    val pan: Float
)

private val memories = listOf(
    RoomMemory("窗台", "10 月 12 日", "第一次在这里醒来", "光落在窗框上，像有人刚走开。", -0.7f),
    RoomMemory("桌面", "11 月 3 日", "决定离开的那晚", "杯子里的水还是温的。", 0f),
    RoomMemory("门边", "今天", "她说过再见", "门缝里还留着走廊的灯。", 0.7f)
)

@Composable
fun MultiWindowHome() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rtm_memory", Context.MODE_PRIVATE) }
    val pinned = remember {
        mutableStateListOf<Int>().apply {
            prefs.getString("pinned", "")?.split(',')
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.filter { it in memories.indices }
                ?.let { addAll(it) }
        }
    }
    var status by remember {
        mutableStateOf(if (pinned.isEmpty()) "这里还没有记忆" else "这里还留着 " + pinned.size + " 枚记忆")
    }
    var pulse by remember { mutableStateOf(-1) }

    fun touch(index: Int) {
        if (pinned.contains(index)) {
            pulse = index
            status = "回放 · " + memories[index].place
            playChime(memories[index].pan)
        } else {
            pinned.add(index)
            prefs.edit().putString("pinned", pinned.joinToString(",")).apply()
            pulse = index
            status = "已记住 · " + memories[index].place
            playChime(memories[index].pan)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(dark).padding(20.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("会记住你的房间", color = Color(0xFFFFF3E2), fontSize = 34.sp)
            Spacer(Modifier.height(8.dp))
            Text(status, color = muted, fontSize = 15.sp)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                memories.forEachIndexed { i, m ->
                    val on = pinned.contains(i)
                    Button(onClick = { touch(i) }) {
                        Text((if (on) "● " else "○ ") + m.place, fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("看向一个位置，捏合留下它。", color = muted, fontSize = 12.sp)
        }
    }

    Subwindow(placement = SubwindowPlacement.Left, offset = DpOffset3D(60.dp, 0.dp, 0.dp)) {
        MemoryCard(0, pinned.contains(0), pulse == 0)
    }
    Subwindow(placement = SubwindowPlacement.Right, offset = DpOffset3D((-60).dp, 0.dp, 0.dp)) {
        MemoryCard(2, pinned.contains(2), pulse == 2)
    }
}

@Composable
private fun MemoryCard(index: Int, pinned: Boolean, pulsing: Boolean) {
    val m = memories[index]
    Column(
        modifier = Modifier
            .width(300.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(dark.copy(alpha = 0.94f))
            .padding(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(if (pinned) amber else Color(0xFF4A443C)))
            Spacer(Modifier.width(8.dp))
            Text(m.place, color = if (pinned) amber else muted, fontSize = 14.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(m.date, color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Text(m.line, color = Color.White, fontSize = 22.sp)
        Spacer(Modifier.height(10.dp))
        Text(m.note, color = Color(0xFFBDB5AC), fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Box(Modifier.width(46.dp).height(2.dp).background(if (pinned) amber else Color(0xFF4A443C)))
    }
}

private fun playChime(pan: Float) {
    try {
        val sr = 44100
        val n = (sr * 0.32).toInt()
        val buf = ShortArray(n * 2)
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            val env = exp(-7.0 * t)
            val v = (sin(2 * PI * 660.0 * t) * 0.30 + sin(2 * PI * 990.0 * t) * 0.12) * env
            val l = (v * (1.0 - pan.coerceAtLeast(0f))).coerceIn(-1.0, 1.0)
            val r = (v * (1.0 + pan.coerceAtMost(0f))).coerceIn(-1.0, 1.0)
            buf[2 * i] = (l * 32767).toInt().toShort()
            buf[2 * i + 1] = (r * 32767).toInt().toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sr)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(buf.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(buf, 0, buf.size)
        track.play()
        Handler(Looper.getMainLooper()).postDelayed({ runCatching { track.release() } }, 700)
        android.util.Log.i("RTM_AUDIO", "chime pan=" + pan)
    } catch (e: Throwable) {
        android.util.Log.e("RTM_AUDIO", "fail " + e)
    }
}
