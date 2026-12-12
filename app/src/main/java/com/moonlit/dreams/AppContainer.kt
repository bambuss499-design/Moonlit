package com.moonlit.dreams

import android.content.Context
import androidx.room.Room
import com.moonlit.dreams.data.db.MoonlitDatabase
import com.moonlit.dreams.data.prefs.SettingsStore
import com.moonlit.dreams.data.voice.VoiceNoteStore

/**
 * Tiny hand-rolled service locator. The app is a single-module offline-first
 * app, so a full DI framework would add weight without benefit.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: MoonlitDatabase = Room.databaseBuilder(
        appContext,
        MoonlitDatabase::class.java,
        "moonlit.db",
    ).fallbackToDestructiveMigration().build()

    val settings: SettingsStore = SettingsStore(appContext)

    val voiceNotes: VoiceNoteStore = VoiceNoteStore(appContext)

    companion object {
        fun from(context: Context): AppContainer =
            (context.applicationContext as MoonlitApp).container
    }
}
