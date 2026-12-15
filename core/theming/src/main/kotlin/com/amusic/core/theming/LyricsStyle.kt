package com.amusic.core.theming

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** How synced lyrics are laid out in the player. */
enum class LyricsStyle(@StringRes val label: Int) {
    CLASSIC(R.string.lyrics_style_classic),
    BOLD(R.string.lyrics_style_bold),
    GLOW(R.string.lyrics_style_glow),
    MARKER(R.string.lyrics_style_marker),
}

/** The chosen style, kept across launches in a small preferences file. */
object LyricsStyleStore {
    private val chosen = mutableStateOf<LyricsStyle?>(null)
    private var context: Context? = null

    @Composable
    fun current(): LyricsStyle {
        val app = LocalContext.current.applicationContext
        remember(app) {
            context = app
            if (chosen.value == null) {
                val saved = runCatching {
                    app.getSharedPreferences("lyrics_style", Context.MODE_PRIVATE).getString("style", null)
                }.getOrNull()
                chosen.value = LyricsStyle.entries.firstOrNull { it.name == saved } ?: LyricsStyle.BOLD
            }
            app
        }
        return chosen.value ?: LyricsStyle.BOLD
    }

    fun choose(style: LyricsStyle) {
        chosen.value = style
        runCatching {
            context?.getSharedPreferences("lyrics_style", Context.MODE_PRIVATE)?.edit()
                ?.putString("style", style.name)?.apply()
        }
    }
}
