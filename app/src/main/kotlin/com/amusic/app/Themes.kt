package com.amusic.app

import com.amusic.core.common.ThemeId
import com.amusic.core.theming.PlayerTheme
import com.amusic.themes.arch.ArchTheme
import com.amusic.themes.botanical.BotanicalTheme
import com.amusic.themes.lime.LimeTheme
import com.amusic.themes.nightblue.NightBlueTheme

/** The only place that knows every theme; add new ones here. */
internal val PlayerThemes: List<PlayerTheme> = listOf(BotanicalTheme, LimeTheme, ArchTheme, NightBlueTheme)

internal fun themeFor(id: ThemeId): PlayerTheme = PlayerThemes.first { it.id == id }
