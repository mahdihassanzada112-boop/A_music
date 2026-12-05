package com.amusic.features.settings

import com.amusic.core.theming.LocalDarkTheme
import com.amusic.core.common.ThemeMode
import com.amusic.core.common.AccentColor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amusic.core.common.OrientationMode
import com.amusic.core.design.ScreenScaffold
import com.amusic.core.theming.PlayerTheme
import com.amusic.core.theming.R as ThemingR

/** Preview, choose and reset themes. Changing a theme never touches playback. */
@Composable
fun ThemesScreen(
    themes: List<PlayerTheme>,
    onBack: () -> Unit,
    viewModel: ThemesViewModel = hiltViewModel(),
) {
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val orientation by viewModel.orientation.collectAsStateWithLifecycle()
    val accents by viewModel.accents.collectAsStateWithLifecycle()
    val mode by viewModel.themeMode.collectAsStateWithLifecycle()
    ScreenScaffold(stringResource(R.string.themes_title)) {
        TextButton(onClick = onBack) { Text(stringResource(ThemingR.string.player_back)) }
        themes.forEach { theme ->
            Text(stringResource(theme.name), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(theme.description))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val accent = accents[theme.id] ?: AccentColor.THEME
                ThemePreview(theme, landscape = false, accent)
                ThemePreview(theme, landscape = true, accent)
            }
            AccentRow(theme, accents[theme.id] ?: AccentColor.THEME) { viewModel.setAccent(theme.id, it) }
            if (theme.id == selected) {
                OutlinedButton(onClick = {}, enabled = false) { Text(stringResource(R.string.theme_in_use)) }
            } else {
                Button(
                    onClick = { viewModel.select(theme.id) },
                    modifier = Modifier.testTag("use_${theme.id.name}"),
                ) { Text(stringResource(R.string.theme_use)) }
            }
        }
        ChoiceGroup(
            title = stringResource(R.string.settings_appearance),
            options = listOf(
                ThemeMode.DARK to stringResource(R.string.settings_dark),
                ThemeMode.LIGHT to stringResource(R.string.settings_light),
                ThemeMode.SYSTEM to stringResource(R.string.settings_follow_system),
            ),
            selected = mode,
            onSelect = viewModel::setThemeMode,
        )
        ChoiceGroup(
            title = stringResource(R.string.settings_orientation),
            options = listOf(
                OrientationMode.AUTO to stringResource(ThemingR.string.orientation_auto),
                OrientationMode.PORTRAIT to stringResource(ThemingR.string.orientation_portrait),
                OrientationMode.LANDSCAPE to stringResource(ThemingR.string.orientation_landscape),
            ),
            selected = orientation,
            onSelect = viewModel::setOrientation,
        )
        OutlinedButton(onClick = viewModel::reset) { Text(stringResource(R.string.themes_reset)) }
    }
}

/** Colour circles; the first one is the theme's own accent. */
@Composable
private fun AccentRow(theme: PlayerTheme, selected: AccentColor, onSelect: (AccentColor) -> Unit) {
    val own = theme.colors(LocalDarkTheme.current).primary
    Row(
        Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AccentColor.entries.forEach { accent ->
            val label = stringResource(accentName(accent))
            Box(
                Modifier.size(48.dp)
                    .selectable(accent == selected, role = Role.RadioButton) { onSelect(accent) }
                    .semantics { contentDescription = label }
                    .border(
                        2.dp,
                        if (accent == selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                        CircleShape,
                    )
                    .padding(6.dp)
                    .background(accent.argb?.let { Color(it) } ?: own, CircleShape),
            )
        }
    }
}

private fun accentName(accent: AccentColor) = when (accent) {
    AccentColor.THEME -> R.string.accent_theme
    AccentColor.ORANGE -> R.string.accent_orange
    AccentColor.PINK -> R.string.accent_pink
    AccentColor.GREEN -> R.string.accent_green
    AccentColor.BLUE -> R.string.accent_blue
    AccentColor.PURPLE -> R.string.accent_purple
    AccentColor.RED -> R.string.accent_red
}
