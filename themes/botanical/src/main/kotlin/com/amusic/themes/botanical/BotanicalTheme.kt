package com.amusic.themes.botanical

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

/** Matte surfaces with soft raised shadows, a blush accent and painted flowers. */
object BotanicalTheme : PlayerTheme {
    override val id = ThemeId.BOTANICAL
    override val name = R.string.theme_botanical
    override val description = R.string.theme_botanical_description

    private val base = Typography()
    override val typography = base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
    )

    override val shapes = Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(26.dp),
    )

    private val dark = darkColorScheme(
        primary = Color(0xFFF2CFC4),
        onPrimary = Color(0xFF2B2F36),
        secondaryContainer = Color(0xFF4A3F42),
        onSecondaryContainer = Color(0xFFF9E3DC),
        background = Color(0xFF2B2F36),
        onBackground = Color(0xFFEEF0F4),
        surface = Color(0xFF2B2F36),
        onSurface = Color(0xFFEEF0F4),
        surfaceVariant = Color(0xFF3A3F49),
        onSurfaceVariant = Color(0xFFA9AFBB),
        surfaceContainer = Color(0xFF30353D),
        surfaceContainerHigh = Color(0xFF363B44),
        surfaceContainerHighest = Color(0xFF3E434D),
    )

    private val light = lightColorScheme(
        primary = Color(0xFF9A4B3C),
        onPrimary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF6DDD4),
        onSecondaryContainer = Color(0xFF3B1A12),
        background = Color(0xFFF8F4EF),
        onBackground = Color(0xFF2A2523),
        surface = Color(0xFFF8F4EF),
        onSurface = Color(0xFF2A2523),
        surfaceVariant = Color(0xFFEADFD8),
        onSurfaceVariant = Color(0xFF5C534F),
        outline = Color(0xFF8C807A),
        surfaceContainer = Color(0xFFF1EAE4),
        surfaceContainerHigh = Color(0xFFEBE2DB),
        surfaceContainerHighest = Color(0xFFE4D9D1),
    )

    override fun colors(dark: Boolean) = if (dark) this.dark else light

    @Composable
    override fun Background(modifier: Modifier) =
        Box(modifier.background(MaterialTheme.colorScheme.background))

    @Composable
    override fun NavigationBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit) =
        BotanicalNavigationBar(items, selected, onSelect)

    @Composable
    override fun MiniPlayer(ui: PlayerUi, position: Position, actions: PlayerActions, onOpen: () -> Unit) =
        BotanicalMiniPlayer(ui, position, actions, onOpen)

    @Composable
    override fun Home(ui: HomeUi, actions: HomeActions) = BotanicalHome(ui, actions)

    @Composable
    override fun PortraitPlayer(ui: PlayerUi, position: Position, actions: PlayerActions) =
        BotanicalPortraitPlayer(ui, position, actions)

    @Composable
    override fun LandscapePlayer(ui: PlayerUi, position: Position, actions: PlayerActions) =
        BotanicalLandscapePlayer(ui, position, actions)

    @Composable
    override fun LandscapeBlock(
        panel: LandscapePanel,
        ui: PlayerUi,
        position: Position,
        actions: PlayerActions,
        layout: LandscapeLayout,
        modifier: Modifier,
    ) = BotanicalLandscapeBlock(panel, ui, position, actions, layout, modifier)

    @Composable
    override fun LandscapePane(modifier: Modifier, content: @Composable () -> Unit) =
        BotanicalLandscapePane(modifier, content)
}
