package com.amusic.core.theming

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.amusic.core.design.Artwork
import com.amusic.core.design.albumArtUri
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

/**
 * The top of the home screen: a row of cover cards (the middle one large, the others smaller and
 * faded) from what was played last, or from the newest songs while nothing was played yet, and
 * under it the song count with "shuffle all" and "rescan".
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeCarousel(ui: HomeUi, actions: HomeActions) {
    val songs = ui.recentlyPlayed.ifEmpty { ui.recentlyAdded }.take(12)
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (songs.isNotEmpty()) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val cardWidth = 200.dp
                val state = rememberPagerState(pageCount = { songs.size })
                val scope = rememberCoroutineScope()
                HorizontalPager(
                    state,
                    contentPadding = PaddingValues(horizontal = (maxWidth - cardWidth) / 2),
                    pageSpacing = 8.dp,
                ) { page ->
                    val song = songs[page]
                    val distance = ((state.currentPage - page) + state.currentPageOffsetFraction)
                        .absoluteValue.coerceIn(0f, 1f)
                    val shape = RoundedCornerShape(24.dp)
                    Column(
                        Modifier.fillMaxWidth()
                            .graphicsLayer {
                                val scale = lerp(1f, 0.82f, distance)
                                scaleX = scale
                                scaleY = scale
                                alpha = lerp(1f, 0.55f, distance)
                            }
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), shape)
                            .clickable {
                                if (page == state.currentPage) {
                                    actions.play(songs, page)
                                } else {
                                    scope.launch { state.animateScrollToPage(page) }
                                }
                            }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Artwork(
                            albumArtUri(song.albumId),
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)),
                        )
                        Text(
                            song.title, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        )
                        Text(
                            song.artist, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                pluralStringResource(R.plurals.home_song_count, ui.songCount, ui.songCount),
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = actions::shuffleAll, enabled = ui.songCount > 0) {
                Text(stringResource(R.string.home_shuffle_all))
            }
            TextButton(onClick = actions::rescan, enabled = ui.status != HomeStatus.SCANNING) {
                Text(stringResource(R.string.home_rescan))
            }
        }
        when {
            ui.status == HomeStatus.SCANNING ->
                Text(stringResource(R.string.home_scanning), Modifier.padding(horizontal = 16.dp))
            ui.status == HomeStatus.FAILED -> Text(
                stringResource(R.string.home_scan_failed),
                Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error,
            )
            ui.songCount == 0 -> Text(stringResource(R.string.home_empty), Modifier.padding(horizontal = 16.dp))
        }
    }
}
