package com.amusic.core.theming

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amusic.core.common.boxBlur
import com.amusic.core.design.Artwork
import com.amusic.core.design.CustomCovers
import com.amusic.core.design.GlassStyle
import com.amusic.core.design.UiPrefs
import com.amusic.core.design.loadArtwork
import com.amusic.core.design.rememberBackgroundPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Width of the glass bar as a share of the screen, like the sample it follows. */
private const val BAR_SHARE = 0.42f

/** The sharp picture behind a glass player (the background picture, else the cover) and a blurred copy. */
internal class GlassPictures(val sharp: ImageBitmap?, val blurred: ImageBitmap?)

@Composable
internal fun rememberGlassPictures(ui: PlayerUi): GlassPictures {
    val context = LocalContext.current
    val photo = rememberBackgroundPhoto()
    val cover by produceState<ImageBitmap?>(null, ui.artworkUri, CustomCovers.version) {
        value = ui.artworkUri?.let { loadArtwork(context, it, 1024) }?.asImageBitmap()
    }
    val picture = photo ?: cover
    val blurred by produceState<ImageBitmap?>(null, picture) {
        value = picture?.let { shown ->
            withContext(Dispatchers.Default) { blurredCopy(shown.asAndroidBitmap()).asImageBitmap() }
        }
    }
    return GlassPictures(picture, blurred)
}

/**
 * The glass player in the style the listener chose. All styles lie over a full-screen picture:
 * the listener's background picture, or else the cover.
 */
@Composable
fun GlassPlayer(ui: PlayerUi, position: Position, actions: PlayerActions) {
    val pics = rememberGlassPictures(ui)
    var origin by remember { mutableStateOf(Offset.Zero) }
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        LeftToRight {
            BoxWithConstraints(
                Modifier.fillMaxSize().background(Color(0xFF15171B))
                    .onGloballyPositioned { origin = it.positionInWindow() },
            ) {
                val size = DpSize(maxWidth, maxHeight)
                when (UiPrefs.glassStyle) {
                    GlassStyle.BAR -> GlassBar(ui, position, actions, pics)
                    GlassStyle.CENTER -> GlassCenter(ui, position, actions, pics)
                    GlassStyle.CARDS -> GlassCards(ui, position, actions, pics)
                    GlassStyle.FRAME -> GlassFrosted(ui, position, actions, pics, origin, size, window = true)
                    GlassStyle.CARD -> GlassFrosted(ui, position, actions, pics, origin, size, window = false)
                }
                Row(Modifier.align(Alignment.TopEnd).statusBarsPadding()) {
                    MoreButton(ui, actions, isLandscape = false)
                    BackButton(actions)
                }
            }
        }
    }
}

/**
 * A tall capsule of frosted glass on the left. Inside the capsule the same picture is blurred, so
 * the glass seems to blur what lies behind it. Cover, title, controls and the lyrics are in the bar.
 */
@Composable
private fun BoxWithConstraintsScope.GlassBar(ui: PlayerUi, position: Position, actions: PlayerActions, pics: GlassPictures) {
    val full = this
    val barWidth = maxWidth * BAR_SHARE
    val shape = RoundedCornerShape(topEnd = barWidth / 2, bottomEnd = barWidth / 2)
    pics.sharp?.let {
        Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.12f)))
    }
    Box(
        Modifier.width(barWidth).fillMaxHeight().clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape),
    ) {
        pics.blurred?.let {
            // Drawn as large as the screen and lined up with it, so it continues
            // the sharp picture seamlessly.
            Image(
                it, null,
                Modifier.requiredSize(full.maxWidth, full.maxHeight)
                    .offset(x = (full.maxWidth - barWidth) / 2),
                contentScale = ContentScale.Crop,
            )
        }
        Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.10f)))
        BarContent(ui, position, actions, barWidth)
    }
}

@Composable
private fun BarContent(ui: PlayerUi, position: Position, actions: PlayerActions, barWidth: androidx.compose.ui.unit.Dp) {
    val inner = barWidth - 28.dp
    // Controls shrink with narrow screens and grow a little on wide ones.
    val k = (inner.value / 128f).coerceIn(0.7f, 1.5f)
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            ui.album.uppercase(),
            fontSize = 10.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))
        Artwork(
            ui.artworkUri,
            Modifier.size(inner * 0.92f).clip(CircleShape).clickable(onClick = actions::changeCover),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            ui.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
        )
        Text(
            ui.artist, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1,
            overflow = TextOverflow.Ellipsis, color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            FavoriteButton(ui, actions, Color.White)
        }
        SeekBar(ui, position, actions, Color.White, Color.White.copy(alpha = 0.3f), Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SmallIcon(if (ui.shuffle) 1f else 0.55f, R.drawable.ic_shuffle, 22.dp * k, actions::toggleShuffle)
            SmallIcon(1f, R.drawable.ic_previous, 26.dp * k, actions::previous)
            PlayButton(ui, actions, 32.dp * k, Color.White, Color(0xFF15171B))
            SmallIcon(1f, R.drawable.ic_next, 26.dp * k, actions::next)
            SmallIcon(
                if (ui.repeat == RepeatUi.OFF) 0.55f else 1f,
                if (ui.repeat == RepeatUi.ONE) R.drawable.ic_repeat_one else R.drawable.ic_repeat,
                22.dp * k, actions::cycleRepeat,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.glass_lyrics), fontSize = 16.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
        )
        GlassLyrics(ui, position, actions, Modifier.weight(1f).fillMaxWidth())
    }
}

@Composable
private fun SmallIcon(alpha: Float, icon: Int, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Icon(
        painterResource(icon), null,
        Modifier.size(size).clip(CircleShape).clickable(onClick = onClick),
        tint = Color.White.copy(alpha = alpha),
    )
}

@Composable
internal fun GlassLyrics(ui: PlayerUi, position: Position, actions: PlayerActions, modifier: Modifier, size: TextUnit = 12.sp) {
    val lyrics = ui.lyrics
    if (lyrics == null) {
        Column(modifier, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.lyrics_none), fontSize = 11.sp, textAlign = TextAlign.Center)
            TextButton(actions::findLyricsOnline) {
                Text(stringResource(R.string.lyrics_find_online), fontSize = 11.sp, color = Color.White)
            }
        }
        return
    }
    val lines = lyrics.parsed.lines
    val active by remember(lyrics) {
        derivedStateOf { lyrics.parsed.activeIndex(position.value, lyrics.offsetMs) }
    }
    val state = rememberLazyListState()
    LaunchedEffect(active) {
        if (active >= 0) state.animateScrollToItem((active - 1).coerceAtLeast(0))
    }
    LazyColumn(modifier, state, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        itemsIndexed(lines) { index, line ->
            val current = index == active
            Text(
                line.text.ifEmpty { " " },
                fontSize = size,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                color = Color.White.copy(alpha = if (current || !lyrics.parsed.synced) 1f else 0.6f),
                style = androidx.compose.ui.text.TextStyle(textDirection = TextDirection.Content),
            )
        }
    }
}

/** A heavily blurred copy of [bitmap], keeping its proportions; it is drawn stretched. */
internal fun blurredCopy(bitmap: Bitmap): Bitmap {
    val width = 180
    val height = (width.toFloat() * bitmap.height / bitmap.width).toInt().coerceAtLeast(1)
    val small = Bitmap.createScaledBitmap(readable(bitmap), width, height, true)
    val pixels = IntArray(width * height)
    small.getPixels(pixels, 0, width, 0, 0, width, height)
    return Bitmap.createBitmap(boxBlur(pixels, width, height, 5), width, height, Bitmap.Config.ARGB_8888)
}

