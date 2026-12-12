package com.moonlit.dreams.data.voice

import android.content.Context
import java.io.File

/**
 * Stores dream voice notes as AAC/M4A files inside the app's private storage.
 * Nothing is uploaded anywhere.
 */
class VoiceNoteStore(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "voice_notes").apply { if (!exists()) mkdirs() }

    fun newFile(): File = File(dir, "dream_${System.currentTimeMillis()}.m4a")

    fun fileFor(relativeName: String?): File? {
        if (relativeName.isNullOrBlank()) return null
        val f = File(dir, relativeName)
        return if (f.exists()) f else null
    }

    fun delete(relativeName: String?) {
        if (relativeName.isNullOrBlank()) return
        File(dir, relativeName).delete()
    }

    fun deleteAll() {
        dir.listFiles()?.forEach { it.delete() }
    }
}
