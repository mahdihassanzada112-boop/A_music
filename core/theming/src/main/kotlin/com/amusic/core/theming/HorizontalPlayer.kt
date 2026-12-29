package com.amusic.core.theming

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.amusic.core.design.Artwork

/**
 * The landscape player for every theme: cover, title and controls on the left, the lyrics big on
 * the right, over a blurred copy of the cover that takes on its colours.
 */
@Composable
fun HorizontalPlayer(ui: PlayerUi, position: Position, actions: PlayerActions) {
    val pics = rememberGlassPictures(ui)
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        LeftToRight {
            Box(Modifier.fillMaxSize().testTag("player_landscape").background(Color(0xFF3A3322))) {
                pics.blurred?.let {
                    Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)))
                }
                Row(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                        .padding(start = 32.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(40.dp),
                ) {
                    Left(ui, position, actions, Modifier.weight(0.42f).fillMaxHeight())
                    Box(Modifier.weight(0.58f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                        if (ui.panel == PlayerPanel.QUEUE) {
                            QueuePanel(ui, actions, Modifier.fillMaxSize())
                        } else {
                            BigLyrics(ui, position, actions)
                        }
                    }
                }
                Row(Modifier.align(Alignment.TopEnd).statusBarsPadding()) {
                    MoreButton(ui, actions, isLandscape = true)
                    BackButton(actions)
                }
            }
        }
    }
}

@Composable
private fun Left(ui: PlayerUi, position: Position, actions: PlayerActions, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // The cover takes what the title, bar and buttons leave of the height.
        val cover = min(maxWidth * 0.75f, (maxHeight - 170.dp).coerceAtLeast(72.dp))
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (ui.visualizer.enabled) {
                VisualizerStage(ui, actions, Modifier.size(cover).clip(RoundedCornerShape(8.dp)).padding(4.dp))
            } else {
                Artwork(
                    ui.artworkUri,
                    Modifier.size(cover).clip(RoundedCornerShape(8.dp)).clickable(onClick = actions::changeCover),
                )
            }
            Spacer(Modifier.height(10.dp))
            SeekBar(ui, position, actions, Color.White, Color.White.copy(alpha = 0.3f), Modifier.fillMaxWidth())
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShuffleButton(ui, actions, Color.White)
                PreviousButton(actions, 28.dp)
                PlayButton(ui, actions, 44.dp, Color.White, Color(0xFF15171B))
                NextButton(actions, 28.dp)
                RepeatButton(ui, actions, Color.White)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                QueueButton(ui, actions, Color.White)
                VisualizerButton(ui, actions, Color.White, stageVisible = true)
            }
        }
    }
}

/**
 * Like the classic 16:9 video: the title and artist, then the line being sung big and bright
 * with the one before and after it faded.
 */
@Composable
private fun BigLyrics(ui: PlayerUi, position: Position, actions: PlayerActions) {
    val lyrics = ui.lyrics
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(ui.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            ui.artist, fontSize = 16.sp, color = Color.White.copy(alpha = 0.7f),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(14.dp))
        if (lyrics == null) {
            Text(stringResource(R.string.lyrics_none), fontSize = 16.sp)
            TextButton(actions::findLyricsOnline) {
                Text(stringResource(R.string.lyrics_find_online), color = Color.White)
            }
        } else {
            val lines = lyrics.parsed.lines
            val active by remember(lyrics) {
                derivedStateOf { lyrics.parsed.activeIndex(position.value, lyrics.offsetMs) }
            }
            val shown = if (lyrics.parsed.synced) (active - 1)..(active + 1) else 0..2
            for (index in shown) {
                val line = lines.getOrNull(index)?.text.orEmpty()
                val current = !lyrics.parsed.synced || index == active
                Text(
                    line.ifEmpty { " " },
                    fontSize = if (current && lyrics.parsed.synced) 30.sp else 20.sp,
                    fontWeight = if (current && lyrics.parsed.synced) FontWeight.Bold else FontWeight.Normal,
                    color = Color.White.copy(alpha = if (current) 1f else 0.55f),
                    style = TextStyle(textDirection = TextDirection.Content),
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
