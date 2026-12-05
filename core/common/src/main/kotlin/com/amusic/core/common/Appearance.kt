package com.amusic.core.common

/** Player themes. The first entry is the default. */
enum class ThemeId {
    BOTANICAL, LIME, ARCH, NIGHT_BLUE;

    companion object {
        fun fromName(name: String?): ThemeId = entries.firstOrNull { it.name == name } ?: BOTANICAL
    }
}

/** The listener's own accent colour for a theme; THEME keeps the designed one. */
enum class AccentColor(val argb: Long?) {
    THEME(null),
    ORANGE(0xFFFF8A50),
    PINK(0xFFF06BD0),
    GREEN(0xFF2FD07F),
    BLUE(0xFF4DA3FF),
    PURPLE(0xFFB98BFF),
    RED(0xFFFF6B6B);

    companion object {
        fun fromName(name: String?): AccentColor = entries.firstOrNull { it.name == name } ?: THEME
    }
}

enum class OrientationMode {
    AUTO, PORTRAIT, LANDSCAPE;

    companion object {
        fun fromName(name: String?): OrientationMode = entries.firstOrNull { it.name == name } ?: AUTO
    }

    /** Which player layout to draw in a window that is currently wide or tall. */
    fun usesLandscape(windowIsWide: Boolean): Boolean = when (this) {
        AUTO -> windowIsWide
        PORTRAIT -> false
        LANDSCAPE -> true
    }
}
