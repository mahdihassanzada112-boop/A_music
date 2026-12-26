package com.amusic.core.theming

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amusic.core.design.Artwork
import kotlin.math.roundToInt

private val Night = Color(0xFF15171B)

/** The line being sung now, or "" when there are no lyrics. */
@Composable
private fun currentLyric(ui: PlayerUi, position: Position): String {
    val active by remember(ui.lyrics) {
        derivedStateOf { ui.lyrics?.let { it.parsed.activeIndex(position.value, it.offsetMs) } ?: -1 }
    }
    return ui.lyrics?.parsed?.lines?.getOrNull(active)?.text.orEmpty()
}

/** Phone volume as a slider, for the card styles. */
@Composable
internal fun VolumeBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var level by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    Slider(
        value = level,
        onValueChange = {
            level = it
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0)
        },
        valueRange = 0f..max.toFloat(),
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White,
            inactiveTrackColor = Color.White.copy(alpha = 0.3f),
        ),
        modifier = modifier,
    )
}

/**
 * Shows [image] as if it filled the whole screen, but only inside this box: the picture seems to
 * continue behind the box. [rootOrigin] and [rootSize] are the screen's place in the window.
 */
@Composable
internal fun Backdrop(
    image: androidx.compose.ui.graphics.ImageBitmap,
    rootOrigin: Offset,
    rootSize: DpSize,
    modifier: Modifier,
    content: @Composable () -> Unit = {},
) {
    var mine by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { mine = it.positionInWindow() }.clipToBounds()) {
        Image(
            image, null,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(rootSize.width, rootSize.height)
                .offset { IntOffset((rootOrigin.x - mine.x).roundToInt(), (rootOrigin.y - mine.y).roundToInt()) },
            contentScale = ContentScale.Crop,
        )
        content()
    }
}

@Composable
private fun Transport(ui: PlayerUi, actions: PlayerActions, big: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        if (big) ShuffleButton(ui, actions, Color.White)
        PreviousButton(actions, 34.dp)
        PlayButton(ui, actions, if (big) 64.dp else 56.dp, Color.White, Night)
        NextButton(actions, 34.dp)
        if (big) RepeatButton(ui, actions, Color.White)
    }
}

/** Title and artist small at the top, big in the middle, the sung line at the bottom. */
@Composable
internal fun GlassCenter(ui: PlayerUi, position: Position, actions: PlayerActions, pics: GlassPictures) {
    Box(Modifier.fillMaxSize()) {
        pics.sharp?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                listOf(ui.title, ui.artist).filter { it.isNotBlank() }.joinToString(" • "),
                fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 96.dp).fillMaxWidth(),
            )
            Spacer(Modifier.weight(1f))
            Text(
                ui.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                ui.artist, fontSize = 14.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
            SeekBar(ui, position, actions, Color.White, Color.White.copy(alpha = 0.3f), Modifier.fillMaxWidth())
            Transport(ui, actions, big = true)
            Spacer(Modifier.weight(1f))
            Text(
                currentLyric(ui, position), fontSize = 16.sp, textAlign = TextAlign.Center,
                maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().height(64.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Two frosted cards over a blurred picture: the player, and below it the lyrics. */
@Composable
internal fun GlassCards(ui: PlayerUi, position: Position, actions: PlayerActions, pics: GlassPictures) {
    Box(Modifier.fillMaxSize()) {
        pics.blurred?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            val card = Modifier.widthIn(max = 420.dp).fillMaxWidth()
            val shape = RoundedCornerShape(32.dp)
            Column(
                card.clip(shape).background(Color.Black.copy(alpha = 0.3f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), shape).padding(16.dp),
            ) {
                Artwork(
                    ui.artworkUri,
                    Modifier.fillMaxWidth().aspectRatio(1.15f).clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = actions::changeCover),
                )
                Spacer(Modifier.height(10.dp))
                Text(ui.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ui.artist, fontSize = 15.sp, color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                SeekBar(ui, position, actions, Color.White, Color.White.copy(alpha = 0.3f), Modifier.fillMaxWidth())
                Transport(ui, actions, big = false)
                VolumeBar(Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(14.dp))
            Column(
                card.clip(shape).background(Color.Black.copy(alpha = 0.3f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), shape).padding(16.dp),
            ) {
                Text(stringResource(R.string.glass_lyrics).uppercase(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                GlassLyrics(ui, position, actions, Modifier.height(104.dp).fillMaxWidth(), 15.sp)
            }
        }
    }
}

/**
 * One frosted card in the middle. With [window] the card has a cut-out in which the sharp
 * picture shows through; without, the cover sits in it as a rounded square.
 */
@Composable
internal fun GlassFrosted(
    ui: PlayerUi,
    position: Position,
    actions: PlayerActions,
    pics: GlassPictures,
    origin: Offset,
    size: DpSize,
    window: Boolean,
) {
    Box(Modifier.fillMaxSize()) {
        val behind = if (window) pics.sharp else pics.blurred
        behind?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (window) 0.08f else 0.18f)))
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            val shape = RoundedCornerShape(34.dp)
            val frost: @Composable () -> Unit = { Box(Modifier.fillMaxSize().background(Color(0xFF5A5650).copy(alpha = 0.55f))) }
            Box(Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(shape).border(1.dp, Color.White.copy(alpha = 0.25f), shape)) {
                pics.blurred?.let { Backdrop(it, origin, size, Modifier.matchParentSize(), frost) }
                    ?: Box(Modifier.matchParentSize().background(Color(0xFF5A5650)))
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    val inner = RoundedCornerShape(24.dp)
                    val cover = Modifier.fillMaxWidth().aspectRatio(1f).clip(inner)
                    val sharp = pics.sharp
                    if (window && sharp != null) {
                        Backdrop(sharp, origin, size, cover)
                    } else {
                        Artwork(ui.artworkUri, cover.clickable(onClick = actions::changeCover))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        ui.title, fontSize = 24.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontFamily = if (window) FontFamily.Serif else FontFamily.Default,
                        fontWeight = if (window) FontWeight.Normal else FontWeight.Bold,
                    )
                    Text(ui.artist, fontSize = 15.sp, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    SeekBar(ui, position, actions, Color.White, Color.White.copy(alpha = 0.3f), Modifier.fillMaxWidth())
                    Transport(ui, actions, big = false)
                    VolumeBar(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
