package com.amusic.app

import com.amusic.core.common.ThemeId
import com.amusic.core.theming.PlayerTheme
import com.amusic.themes.botanical.BotanicalTheme
import com.amusic.themes.lime.LimeTheme

/** The only place that knows every theme; add new ones here. */
internal val PlayerThemes: List<PlayerTheme> = listOf(BotanicalTheme, LimeTheme)

internal fun themeFor(id: ThemeId): PlayerTheme = PlayerThemes.first { it.id == id }
