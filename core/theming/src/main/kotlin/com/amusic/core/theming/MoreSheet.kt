package com.amusic.core.theming

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.amusic.core.design.GlassStyle
import com.amusic.core.design.UiPrefs

/**
 * One "more" button for the player's top bar. Everything that is not needed every moment
 * (speed, sleep timer, equalizer, background studio, video, orientation) is in its sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MoreButton(ui: PlayerUi, actions: PlayerActions, isLandscape: Boolean) {
    var open by remember { mutableStateOf(false) }
    // Switching orientation rebuilds the screen; the sheet should not stay over it.
    androidx.compose.runtime.LaunchedEffect(isLandscape) { open = false }
    IconButton({ open = true }, Modifier.testTag("player_more")) {
        Icon(Icons.Filled.MoreVert, stringResource(R.string.player_more))
    }
    if (open) {
        ModalBottomSheet(onDismissRequest = { open = false }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SpeedMenu(ui, actions)
                    SleepMenu(ui, actions)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SheetAction(R.drawable.ic_equalizer, R.string.player_equalizer) { open = false; actions.openEqualizer() }
                    SheetAction(R.drawable.ic_studio, R.string.player_studio) { open = false; actions.openBackgroundStudio() }
                    SheetAction(R.drawable.ic_video, R.string.player_video) { open = false; actions.openVideoCreator() }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SheetAction(R.drawable.ic_photo, R.string.player_cover_picture) { open = false; actions.changeCover() }
                    SheetAction(R.drawable.ic_photo, R.string.background_title) { open = false; actions.changeBackground() }
                }
                val context = androidx.compose.ui.platform.LocalContext.current
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.glass_view))
                    androidx.compose.material3.Switch(
                        UiPrefs.glassView,
                        { UiPrefs.setGlassView(context, it) },
                    )
                }
                if (UiPrefs.glassView) {
                    Text(stringResource(R.string.glass_style))
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val styles = listOf(
                            GlassStyle.BAR to R.string.glass_style_bar,
                            GlassStyle.CENTER to R.string.glass_style_center,
                            GlassStyle.CARDS to R.string.glass_style_cards,
                            GlassStyle.FRAME to R.string.glass_style_frame,
                            GlassStyle.CARD to R.string.glass_style_card,
                        )
                        styles.forEach { (style, label) ->
                            androidx.compose.material3.FilterChip(
                                selected = UiPrefs.glassStyle == style,
                                onClick = { UiPrefs.setGlassStyle(context, style) },
                                label = { Text(stringResource(label)) },
                            )
                        }
                    }
                }
                OrientationControls(ui, actions, isLandscape)
            }
        }
    }
}

@Composable
private fun SheetAction(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    TextButton(onClick) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), stringResource(label), tint = LocalContentColor.current)
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = LocalContentColor.current)
        }
    }
}
