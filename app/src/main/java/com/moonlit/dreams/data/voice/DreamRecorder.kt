package com.moonlit.dreams.data.voice

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Minimal, reliable voice-note recorder.
 *
 * Records AAC in an MP4 container to the app's private storage.
 *
 * Speech-to-text: the recording screen uses Android's on-device
 * SpeechRecognizer (see [com.moonlit.dreams.ui.screens.Dictation]) which is
 * free, offline-capable on modern devices and never leaves the phone when the
 * device supports on-device recognition. A raw audio note can also be kept.
 */
class DreamRecorder(private val context: Context, private val target: File) {

    private var recorder: MediaRecorder? = null
    private var startedAt: Long = 0

    fun start() {
        target.parentFile?.mkdirs()
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64_000)
            setAudioSamplingRate(44_100)
            setOutputFile(target.absolutePath)
            prepare()
            start()
        }
        recorder = mediaRecorder
        startedAt = System.currentTimeMillis()
    }

    /** Returns the file and its real duration in milliseconds, or null when nothing usable was captured. */
    fun stop(): Pair<File, Long>? {
        val r = recorder ?: return null
        recorder = null
        val ok = runCatching { r.stop() }.isSuccess
        runCatching { r.release() }
        if (!ok || !target.exists() || target.length() == 0L) return null
        val duration = fileDurationMs(target)
            .takeIf { it > 0 }
            ?: (System.currentTimeMillis() - startedAt)
        return target to duration
    }

    private fun fileDurationMs(file: File): Long = runCatching {
        val retriever = android.media.MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
        } finally {
            retriever.release()
        }
    }.getOrDefault(0L)

    fun cancel() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        target.delete()
    }
}
