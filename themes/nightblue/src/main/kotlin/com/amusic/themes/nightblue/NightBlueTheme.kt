package com.amusic.themes.nightblue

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

/** Deep navy with an electric blue glow, tight corners and a glowing play button. */
object NightBlueTheme : PlayerTheme {
    override val id = ThemeId.NIGHT_BLUE
    override val name = R.string.theme_night_blue
    override val description = R.string.theme_night_blue_description

    private val base = Typography()
    override val typography = base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
    )

    override val shapes = Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(22.dp),
    )

    private val dark = darkColorScheme(
        primary = Color(0xFF8F97FF),
        onPrimary = Color(0xFF05040F),
        secondaryContainer = Color(0xFF1019C8),
        onSecondaryContainer = Color(0xFFFFFFFF),
        background = Color(0xFF05040F),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF05040F),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF17163A),
        onSurfaceVariant = Color(0xFFA9ADCF),
        surfaceContainer = Color(0xFF12113A),
        surfaceContainerHigh = Color(0xFF181745),
        surfaceContainerHighest = Color(0xFF1F1E52),
    )

    private val light = lightColorScheme(
        primary = Color(0xFF1019C8),
        onPrimary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDADCFF),
        onSecondaryContainer = Color(0xFF050A5C),
        background = Color(0xFFF5F5FC),
        onBackground = Color(0xFF15142A),
        surface = Color(0xFFF5F5FC),
        onSurface = Color(0xFF15142A),
        surfaceVariant = Color(0xFFE2E3F2),
        onSurfaceVariant = Color(0xFF4B4D6B),
        surfaceContainer = Color(0xFFECEDF8),
        surfaceContainerHigh = Color(0xFFE5E6F4),
        surfaceContainerHighest = Color(0xFFDEDFF0),
    )

    override fun colors(dark: Boolean) = if (dark) this.dark else light

    @Composable
    override fun Background(modifier: Modifier) =
        Box(modifier.background(MaterialTheme.colorScheme.background))

    @Composable
    override fun NavigationBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit) =
        NightBlueNavigationBar(items, selected, onSelect)

    @Composable
    override fun MiniPlayer(ui: PlayerUi, position: Position, actions: PlayerActions, onOpen: () -> Unit) =
        NightBlueMiniPlayer(ui, position, actions, onOpen)

    @Composable
    override fun Home(ui: HomeUi, actions: HomeActions) = NightBlueHome(ui, actions)

    @Composable
    override fun PortraitPlayer(ui: PlayerUi, position: Position, actions: PlayerActions) =
        NightBluePortraitPlayer(ui, position, actions)

    @Composable
    override fun LandscapePlayer(ui: PlayerUi, position: Position, actions: PlayerActions) =
        NightBlueLandscapePlayer(ui, position, actions)

    @Composable
    override fun LandscapeBlock(
        panel: LandscapePanel,
        ui: PlayerUi,
        position: Position,
        actions: PlayerActions,
        layout: LandscapeLayout,
        modifier: Modifier,
    ) = NightBlueLandscapeBlock(panel, ui, position, actions, layout, modifier)

    @Composable
    override fun LandscapePane(modifier: Modifier, content: @Composable () -> Unit) =
        NightBlueLandscapePane(modifier, content)
}
