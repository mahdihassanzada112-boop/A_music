package com.amusic.core.storage

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.amusic.core.common.AccentColor
import com.amusic.core.common.AutoBackground
import com.amusic.core.common.BackgroundSettings
import com.amusic.core.common.BuiltInPreset
import com.amusic.core.common.EqPreset
import com.amusic.core.common.EqualizerSettings
import com.amusic.core.common.LandscapeLayout
import com.amusic.core.common.LandscapePanel
import com.amusic.core.common.OrientationMode
import com.amusic.core.common.ThemeId
import com.amusic.core.common.ThemeMode
import com.amusic.core.common.VisualizerColor
import com.amusic.core.common.VisualizerSettings
import com.amusic.core.common.VisualizerStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun defaultsToSystemThenPersistsChoice() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("test.preferences_pb")
        }
        val repository = SettingsRepository(store)
        assertEquals(ThemeMode.SYSTEM, repository.themeMode.first())
        repository.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, repository.themeMode.first())
    }

    @Test
    fun themeSettingsPersistAndReset() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("theme.preferences_pb")
        }
        val repository = SettingsRepository(store)
        repository.setThemeMode(ThemeMode.LIGHT)
        repository.setThemeId(ThemeId.ARCH)
        repository.setOrientationMode(OrientationMode.LANDSCAPE)
        repository.setAccent(ThemeId.ARCH, AccentColor.BLUE)
        assertEquals(AccentColor.BLUE, repository.accent(ThemeId.ARCH).first())
        assertEquals(AccentColor.THEME, repository.accent(ThemeId.BOTANICAL).first())
        assertEquals(ThemeId.ARCH, repository.themeId.first())
        assertEquals(OrientationMode.LANDSCAPE, repository.orientationMode.first())

        repository.resetThemeSettings()
        assertEquals(AccentColor.THEME, repository.accent(ThemeId.ARCH).first())
        assertEquals(ThemeId.BOTANICAL, repository.themeId.first())
        assertEquals(OrientationMode.AUTO, repository.orientationMode.first())
        assertEquals(ThemeMode.LIGHT, repository.themeMode.first())
    }

    @Test
    fun visualizerSettingsPersistWithinLimits() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("visualizer.preferences_pb")
        }
        val repository = SettingsRepository(store)
        assertEquals(VisualizerSettings(), repository.visualizer.first())
        repository.setVisualizer(
            VisualizerSettings(true, VisualizerStyle.CIRCULAR, VisualizerColor.CYAN, 9f, 0.7f, 0f),
        )
        assertEquals(
            VisualizerSettings(true, VisualizerStyle.CIRCULAR, VisualizerColor.CYAN, 1.5f, 0.7f, 0.5f),
            repository.visualizer.first(),
        )
    }

    @Test
    fun backgroundPersistsAndKeepsEveryQuickChange() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("background.preferences_pb")
        }
        val repository = SettingsRepository(store)
        assertEquals(BackgroundSettings(), repository.background.first())
        repository.updateBackground { it.copy(enabled = true, fpsLimit = 45) }
        repository.updateBackground { it.copy(scene = BuiltInPreset.CONCERT.scene) }
        repository.updateBackground { it.copy(auto = AutoBackground.SHUFFLE, batterySaver = true) }
        assertEquals(
            BackgroundSettings(true, BuiltInPreset.CONCERT.scene, AutoBackground.SHUFFLE, true, 45),
            repository.background.first(),
        )
        repository.updateBackground { it.copy(fpsLimit = 1_000) }
        assertEquals(BackgroundSettings.DEFAULT_FPS, repository.background.first().fpsLimit)
    }

    @Test
    fun equalizerPersistsPresetsAndCustomCurves() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("eq.preferences_pb")
        }
        val repository = SettingsRepository(store)
        assertEquals(EqualizerSettings(), repository.equalizer.first())
        repository.updateEqualizer { it.copy(enabled = true, bass = 5f).choose(EqPreset.ROCK) }
        assertEquals(EqPreset.ROCK.bands, repository.equalizer.first().bands)
        assertEquals(1f, repository.equalizer.first().bass)
        repository.updateEqualizer { it.withBand(2, -7f) }
        val custom = repository.equalizer.first()
        assertEquals(EqPreset.CUSTOM, custom.preset)
        assertEquals(-7f, custom.bands[2])
    }

    @Test
    fun eachThemeKeepsItsOwnLandscapeLayout() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("layout.preferences_pb")
        }
        val repository = SettingsRepository(store)
        assertEquals(null, repository.landscapeLayout(ThemeId.ARCH).first())
        repository.updateLandscapeLayout(ThemeId.ARCH) { LandscapeLayout.ThreeColumns }
        repository.updateLandscapeLayout(ThemeId.BOTANICAL) { LandscapeLayout.TwoColumns }
        repository.updateLandscapeLayout(ThemeId.ARCH) { it!!.hide(LandscapePanel.QUEUE) }
        assertEquals(
            LandscapeLayout.ThreeColumns.hide(LandscapePanel.QUEUE),
            repository.landscapeLayout(ThemeId.ARCH).first(),
        )
        assertEquals(LandscapeLayout.TwoColumns, repository.landscapeLayout(ThemeId.BOTANICAL).first())
        repository.updateLandscapeLayout(ThemeId.ARCH) { null }
        assertEquals(null, repository.landscapeLayout(ThemeId.ARCH).first())
    }
}
