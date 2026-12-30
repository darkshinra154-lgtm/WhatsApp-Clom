package com.example.whatsapp.presentation.chatscreen.components

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import java.io.File

class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): File? {
        return try {
            stopRecording()
            val outFile = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = r
            currentFile = outFile
            startTimeMs = System.currentTimeMillis()
            outFile
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Failed to start recording: ${e.message}")
            recorder?.release()
            recorder = null
            null
        }
    }

    fun stopRecording(): Pair<File, Int>? {
        val r = recorder ?: return null
        val file = currentFile
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
        return try {
            r.stop()
            r.release()
            recorder = null
            currentFile = null
            if (file != null && file.exists()) file to elapsedSec else null
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Failed to stop recording: ${e.message}")
            try { r.release() } catch (_: Exception) {}
            recorder = null
            file?.delete()
            currentFile = null
            null
        }
    }

    fun cancelRecording() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
            currentFile?.delete()
            currentFile = null
        }
    }
}

class VoicePlayerHelper {
    private var mediaPlayer: MediaPlayer? = null
    private var playingPath: String? = null

    fun playOrPause(
        path: String,
        speed: Float = 1.0f,
        onProgress: (Float) -> Unit,
        onCompleted: () -> Unit
    ): Boolean {
        return try {
            if (playingPath == path && mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                return false
            }
            stop()
            val mp = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                try {
                    playbackParams = PlaybackParams().setSpeed(speed)
                } catch (_: Exception) {}
                setOnCompletionListener {
                    playingPath = null
                    onProgress(0f)
                    onCompleted()
                }
                start()
            }
            mediaPlayer = mp
            playingPath = path
            true
        } catch (e: Exception) {
            Log.e("VoicePlayer", "Playback failed: ${e.message}")
            onCompleted()
            false
        }
    }

    fun currentProgress(): Float {
        val mp = mediaPlayer ?: return 0f
        val d = mp.duration.takeIf { it > 0 } ?: return 0f
        return (mp.currentPosition.toFloat() / d.toFloat()).coerceIn(0f, 1f)
    }

    fun seekTo(fraction: Float) {
        try {
            mediaPlayer?.let { mp ->
                val d = mp.duration
                if (d > 0) {
                    mp.seekTo((d * fraction.coerceIn(0f, 1f)).toInt())
                }
            }
        } catch (_: Exception) {}
    }

    fun isPlaying(path: String): Boolean {
        return playingPath == path && runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)
    }

    fun setSpeed(speed: Float) {
        try {
            mediaPlayer?.let {
                it.playbackParams = PlaybackParams().setSpeed(speed)
            }
        } catch (_: Exception) {}
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        } finally {
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null
            playingPath = null
        }
    }
}
