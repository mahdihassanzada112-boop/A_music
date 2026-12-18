package com.amusic.app

import org.junit.Rule
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.amusic.core.theming.R as ThemingR
import com.amusic.core.common.ThemeId
import com.amusic.core.common.OrientationMode
import androidx.test.core.app.ActivityScenario
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.material3.darkColorScheme
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.amusic.core.common.BackgroundScene
import com.amusic.core.common.BackgroundStyle
import com.amusic.core.common.VideoClip
import com.amusic.core.common.VideoFormat
import com.amusic.core.common.parseLyrics
import com.amusic.features.video.VideoExporter
import com.amusic.features.video.VideoOptions
import com.amusic.features.video.VideoSaver
import com.amusic.features.video.VideoSource
import com.amusic.features.video.renderer
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Encodes short videos for real and reads them back. */
@RunWith(AndroidJUnit4::class)
class VideoExportTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun playerOpensTheVideoScreen() = runBlocking {
        val songs = DeviceFixture.prepareSongs()
        val settings = DeviceFixture.access.settings()
        val player = DeviceFixture.access.player()
        settings.resetThemeSettings()
        ActivityScenario.launch(MainActivity::class.java).use {
            withContext(Dispatchers.Main) { player.play(songs, 0) }
            for (theme in ThemeId.entries) {
                settings.setOrientationMode(OrientationMode.PORTRAIT)
                settings.setThemeId(theme)
                waitForTag("mini_player")
                compose.onNodeWithTag("mini_player").performClick()
                waitForTag("player_portrait")
                compose.onNodeWithTag("player_more").performClick()
                compose.waitForIdle()
                compose.onNodeWithContentDescription(
                    DeviceFixture.context.getString(ThemingR.string.player_video),
                ).performClick()
                waitForTag("video_preview")
                // Back to the player, then to the screen with the mini player.
                it.onActivity { activity -> activity.onBackPressedDispatcher.onBackPressed() }
                waitForTag("player_portrait")
                it.onActivity { activity -> activity.onBackPressedDispatcher.onBackPressed() }
            }
            withContext(Dispatchers.Main) { player.togglePlay() }
        }
        settings.resetThemeSettings()
    }

    private fun waitForTag(tag: String) = compose.waitUntil(20_000) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes(atLeastOneRootRequired = false).size == 1
    }

    @Test
    fun exportsEveryShapeWithPictureAndSound() = runBlocking {
        val context = DeviceFixture.context
        val song = DeviceFixture.prepareSongs()[0]
        val scene = BackgroundScene(
            listOf(BackgroundStyle.MESH, BackgroundStyle.PARTICLES).map(BackgroundScene::defaultLayer),
        )
        val source = VideoSource(song, null, parseLyrics("[00:01.00]سلام\n[00:02.00]second line"), 0, scene)
        for (format in VideoFormat.entries) {
            val file = withTimeout(180_000) {
                VideoExporter.export(
                    context,
                    Uri.parse(song.contentUri),
                    VideoClip(1_000, 4_000),
                    format,
                    renderer = { source.renderer(VideoOptions(format = format), darkColorScheme()) },
                )
            }
            MediaMetadataRetriever().apply {
                setDataSource(file.path)
                fun read(key: Int) = extractMetadata(key)
                assertEquals("yes", read(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO))
                assertEquals("yes", read(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO))
                val duration = read(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
                assertTrue("duration $duration", abs(duration - 3_000) < 500)
                var width = read(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)!!.toInt()
                var height = read(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)!!.toInt()
                // Upright video is usually stored sideways with a rotation mark.
                val rotation = read(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toInt() ?: 0
                if (rotation % 180 != 0) width = height.also { height = width }
                // A device encoder may only offer a smaller size; the shape must hold.
                val expected = format.width.toFloat() / format.height
                assertTrue("$format came out ${width}x$height", abs(width.toFloat() / height - expected) < 0.05f)
                // The picture is the drawn frame, not the blank image underneath.
                val picture = getFrameAtTime(1_500_000)!!
                val bright = (0 until picture.width step 4).any { x ->
                    (0 until picture.height step 4).any { y -> picture.getPixel(x, y) and 0xFF > 200 }
                }
                assertTrue("$format has an empty picture", bright)
                release()
            }
            val saved = VideoSaver.save(context, file, "amusic test")
            context.contentResolver.openInputStream(saved)!!.use { assertTrue(it.read() >= 0) }
            context.contentResolver.delete(saved, null, null)
            file.delete()
        }
    }
}
