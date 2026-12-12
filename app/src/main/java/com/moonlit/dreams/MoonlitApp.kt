package com.moonlit.dreams

import android.app.Application

/**
 * Moonlit Dreams application entry point.
 *
 * Holds a single, lazily created app container so that every ViewModel and
 * background component (alarms, notifications) shares one database instance.
 */
class MoonlitApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
