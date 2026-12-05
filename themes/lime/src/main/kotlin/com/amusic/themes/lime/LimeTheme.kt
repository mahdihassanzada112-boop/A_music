package com.amusic.themes.lime

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amusic.core.common.LandscapeLayout
import com.amusic.core.common.LandscapePanel
import com.amusic.core.common.ThemeId
import com.amusic.core.theming.HomeActions
import com.amusic.core.theming.HomeUi
import com.amusic.core.theming.NavItem
import com.amusic.core.theming.PlayerActions
import com.amusic.core.theming.PlayerTheme
import com.amusic.core.theming.PlayerUi
import com.amusic.core.theming.Position

/** Near-black, one lime accent, pill and circle shapes. */
object LimeTheme : PlayerTheme {
    override val id = ThemeId.LIME
    override val name = R.string.theme_lime
    override val description = R.string.theme_lime_description

    private val base = Typography()
    override val typography = base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
    )

    override val shapes = Shapes(
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(30.dp),
    )

    private val dark = darkColorScheme(
        primary = Color(0xFFC8DE5A),
        onPrimary = Color(0xFF0D0B12),
        secondaryContainer = Color(0xFF343B1B),
        onSecondaryContainer = Color(0xFFEAF5AE),
        background = Color(0xFF0D0B12),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF0D0B12),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF2A2634),
        onSurfaceVariant = Color(0xFFA6A2B1),
        surfaceContainer = Color(0xFF1E1B27),
        surfaceContainerHigh = Color(0xFF262231),
        surfaceContainerHighest = Color(0xFF2E2A3A),
    )

    private val light = lightColorScheme(
        primary = Color(0xFF56660A),
        onPrimary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE3F09A),
        onSecondaryContainer = Color(0xFF191E00),
        background = Color(0xFFFAF9F6),
        onBackground = Color(0xFF17151C),
        surface = Color(0xFFFAF9F6),
        onSurface = Color(0xFF17151C),
        surfaceVariant = Color(0xFFE7E5DF),
        onSurfaceVariant = Color(0xFF55525D),
        surfaceContainer = Color(0xFFF0EEE9),
        surfaceContainerHigh = Color(0xFFE9E7E1),
        surfaceContainerHighest = Color(0xFFE2E0D9),
    )

    override fun colors(dark: Boolean) = if (dark) this.dark else light

    @Composable
    override fun Background(modifier: Modifier) =
        Box(modifier.background(MaterialTheme.colorScheme.background))

    @Composable
    override fun NavigationBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit) =
        LimeNavigationBar(items, selected, onSelect)

    @Composable
    override fun MiniPlayer(ui: PlayerUi, position: Position, actions: PlayerActions, onOpen: () -> Unit) =
        LimeMiniPlayer(ui, position, actions, onOpen)

    @Composable
    override fun Home(ui: HomeUi, actions: HomeActions) = LimeHome(ui, actions)

    @Composable
    override fun PortraitPlayer(ui: PlayerUi, position: Position, actions: PlayerActions) =
        LimePortraitPlayer(ui, position, actions)

    @Composable
    override fun LandscapePlayer(ui: PlayerUi, position: Position, actions: PlayerActions) =
        LimeLandscapePlayer(ui, position, actions)

    @Composable
    override fun LandscapeBlock(
        panel: LandscapePanel,
        ui: PlayerUi,
        position: Position,
        actions: PlayerActions,
        layout: LandscapeLayout,
        modifier: Modifier,
    ) = LimeLandscapeBlock(panel, ui, position, actions, layout, modifier)

    @Composable
    override fun LandscapePane(modifier: Modifier, content: @Composable () -> Unit) =
        LimeLandscapePane(modifier, content)
}
