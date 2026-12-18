package com.amusic.core.design

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Small interface choices that need no database: what the navigation bar shows. */
object UiPrefs {
    private const val FILE = "ui_prefs"
    private const val ONLINE = "show_online"
    private var loaded = false

    /** The online tab is on by default and can be hidden from settings. */
    var showOnline by mutableStateOf(true)
        private set

    /** Reads the stored choices once; cheap to call again. */
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        showOnline = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(ONLINE, true)
    }

    fun setShowOnline(context: Context, show: Boolean) {
        showOnline = show
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(ONLINE, show).apply()
    }
}
