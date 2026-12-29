package com.amusic.themes.arch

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

/** Soft raised surfaces, a purple accent and a U-shaped cover ringed by the progress. */
object ArchTheme : PlayerTheme {
    override val id = ThemeId.ARCH
    override val name = R.string.theme_arch
    override val description = R.string.theme_arch_description

    private val base = Typography()
    override val typography = base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
    )

    override val shapes = Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
    )

    private val dark = darkColorScheme(
        primary = Color(0xFFC27BFF),
        onPrimary = Color(0xFF1A0730),
        secondaryContainer = Color(0xFF2E1B55),
        onSecondaryContainer = Color(0xFFE9D5FF),
        background = Color(0xFF0C0E24),
        onBackground = Color(0xFFE4E6FF),
        surface = Color(0xFF0C0E24),
        onSurface = Color(0xFFE4E6FF),
        surfaceVariant = Color(0xFF1B1E44),
        onSurfaceVariant = Color(0xFF9A9FC4),
        surfaceContainer = Color(0xFF111430),
        surfaceContainerHigh = Color(0xFF161936),
        surfaceContainerHighest = Color(0xFF1D2040),
    )

    private val light = lightColorScheme(
        primary = Color(0xFF6D1FB0),
        onPrimary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE9DCFA),
        onSecondaryContainer = Color(0xFF2A0A47),
        background = Color(0xFFF3F1FA),
        onBackground = Color(0xFF1F1B2E),
        surface = Color(0xFFF3F1FA),
        onSurface = Color(0xFF1F1B2E),
        surfaceVariant = Color(0xFFE3DEF2),
        onSurfaceVariant = Color(0xFF4E4866),
        outline = Color(0xFF857E9E),
        surfaceContainer = Color(0xFFEBE7F6),
        surfaceContainerHigh = Color(0xFFE5E0F2),
        surfaceContainerHighest = Color(0xFFDED8EE),
    )

    override fun colors(dark: Boolean) = if (dark) this.dark else light

    @Composable
    override fun Background(modifier: Modifier) =
        Box(modifier.background(MaterialTheme.colorScheme.background))

    @Composable
    override fun NavigationBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit) =
        ArchNavigationBar(items, selected, onSelect)

    @Composable
    override fun MiniPlayer(ui: PlayerUi, position: Position, actions: PlayerActions, onOpen: () -> Unit) =
        ArchMiniPlayer(ui, position, actions, onOpen)

    @Composable
    override fun Home(ui: HomeUi, actions: HomeActions) = ArchHome(ui, actions)

    @Composable
    override fun PortraitPlayer(ui: PlayerUi, position: Position, actions: PlayerActions) =
        ArchPortraitPlayer(ui, position, actions)

    @Composable
    override fun LandscapePlayer(ui: PlayerUi, position: Position, actions: PlayerActions) =
        ArchLandscapePlayer(ui, position, actions)

    @Composable
    override fun LandscapeBlock(
        panel: LandscapePanel,
        ui: PlayerUi,
        position: Position,
        actions: PlayerActions,
        layout: LandscapeLayout,
        modifier: Modifier,
    ) = ArchLandscapeBlock(panel, ui, position, actions, layout, modifier)

    @Composable
    override fun LandscapePane(modifier: Modifier, content: @Composable () -> Unit) =
        ArchLandscapePane(modifier, content)
}
