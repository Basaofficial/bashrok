package com.basa.bashrok.ui

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

class Recorder(private val ctx: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    var startedAt = 0L
        private set

    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(ctx) else MediaRecorder()

    fun start(): Boolean {
        return try {
            val dir = File(ctx.filesDir, "audio").apply { mkdirs() }
            val f = File(dir, "audio_${System.currentTimeMillis()}.m4a")
            val r = newRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(128_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            rec = r; file = f; startedAt = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            rec?.release(); rec = null
            false
        }
    }

    fun amplitude(): Int = try { rec?.maxAmplitude ?: 0 } catch (_: Exception) { 0 }

    /** Vraća snimljeni fajl i trajanje, ili null ako snimak nije uspio. */
    fun stop(): Pair<File, Long>? {
        val r = rec ?: return null
        val dur = System.currentTimeMillis() - startedAt
        rec = null
        return try {
            r.stop(); r.release()
            file?.let { it to dur }
        } catch (_: Exception) {
            r.release(); file?.delete(); null
        }
    }

    fun cancel() {
        stop()?.first?.delete()
    }
}

object AudioPlayer {
    var current by mutableStateOf<String?>(null)
        private set
    var paused by mutableStateOf(false)
        private set
    private var mp: MediaPlayer? = null

    fun toggle(path: String) {
        val m = mp
        if (current == path && m != null) {
            if (m.isPlaying) { m.pause(); paused = true } else { m.start(); paused = false }
            return
        }
        stop()
        try {
            val p = MediaPlayer()
            p.setDataSource(path)
            p.prepare()
            p.setOnCompletionListener { stop() }
            p.start()
            mp = p; current = path; paused = false
        } catch (_: Exception) {
            stop()
        }
    }

    fun progress(): Float = mp?.let { if (it.duration > 0) it.currentPosition.toFloat() / it.duration else 0f } ?: 0f

    fun stop() {
        try { mp?.release() } catch (_: Exception) {}
        mp = null; current = null; paused = false
    }
}

fun fmtDur(ms: Long): String {
    val s = ms / 1000
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
