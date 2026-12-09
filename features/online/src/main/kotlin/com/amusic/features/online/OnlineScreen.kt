package com.amusic.features.online

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.amusic.core.common.OnlineTrack
import com.amusic.core.design.Artwork

@Composable
fun OnlineScreen(viewModel: OnlineViewModel = hiltViewModel()) {
    Column(Modifier.fillMaxSize().testTag("online_screen")) {
        Text(
            stringResource(R.string.online_title),
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.headlineSmall,
        )
        LazyRow(contentPadding = PaddingValues16, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(OnlineTab.entries) { tab ->
                FilterChip(
                    selected = tab == viewModel.tab,
                    onClick = { viewModel.tab = tab },
                    label = { Text(stringResource(tab.label())) },
                )
            }
        }
        when (viewModel.tab) {
            OnlineTab.RADIO -> Radio(viewModel)
            OnlineTab.MUSIC -> FreeMusic(viewModel)
            OnlineTab.PODCASTS -> Podcasts(viewModel)
            OnlineTab.LINK -> Link(viewModel)
        }
    }
}

private val PaddingValues16 = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)

private fun OnlineTab.label() = when (this) {
    OnlineTab.RADIO -> R.string.online_radio
    OnlineTab.MUSIC -> R.string.online_music
    OnlineTab.PODCASTS -> R.string.online_podcasts
    OnlineTab.LINK -> R.string.online_link
}

@Composable
private fun Radio(vm: OnlineViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        SearchField(query, { query = it }, stringResource(R.string.online_search_radio)) {
            vm.loadRadio(RadioKind.SEARCH, query)
        }
        LazyRow(contentPadding = PaddingValues16, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(RadioKind.POPULAR, RadioKind.PERSIAN, RadioKind.SAVED)) { kind ->
                FilterChip(
                    selected = vm.radioKind == kind,
                    onClick = { vm.loadRadio(kind) },
                    label = {
                        Text(
                            stringResource(
                                when (kind) {
                                    RadioKind.PERSIAN -> R.string.online_persian
                                    RadioKind.SAVED -> R.string.online_saved
                                    else -> R.string.online_popular
                                },
                            ),
                        )
                    },
                )
            }
        }
        Results(vm.radio, stringResource(R.string.online_nothing), Modifier.weight(1f)) { stations ->
            itemsIndexed(stations) { index, station ->
                TrackRow(station, onClick = { vm.play(stations, index) }) {
                    IconButton({ vm.toggleStation(station) }) {
                        val saved = vm.isSaved(station)
                        Icon(
                            Icons.Filled.Star,
                            stringResource(if (saved) R.string.online_unsave else R.string.online_save),
                            tint = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeMusic(vm: OnlineViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var key by rememberSaveable { mutableStateOf("") }
    if (vm.jamendoKey.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.online_key_help))
            OutlinedTextField(
                key, { key = it },
                Modifier.fillMaxWidth().testTag("jamendo_key"),
                label = { Text(stringResource(R.string.online_key)) },
                singleLine = true,
            )
            Button({ vm.saveJamendoKey(key) }, enabled = key.isNotBlank()) { Text(stringResource(R.string.online_key_save)) }
        }
        return
    }
    LaunchedEffect(vm.jamendoKey) { if (vm.music.items.isEmpty() && !vm.music.busy) vm.loadMusic("") }
    Column(Modifier.fillMaxSize()) {
        SearchField(query, { query = it }, stringResource(R.string.online_search_music)) { vm.loadMusic(query) }
        Results(vm.music, stringResource(R.string.online_nothing), Modifier.weight(1f)) { tracks ->
            itemsIndexed(tracks) { index, track -> TrackRow(track, onClick = { vm.play(tracks, index) }) }
            item { TextButton({ vm.saveJamendoKey("") }) { Text(stringResource(R.string.online_key_change)) } }
        }
    }
}

@Composable
private fun Podcasts(vm: OnlineViewModel) {
    val open = vm.openPodcast
    if (open != null) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(vm::closePodcast) { Text(stringResource(R.string.online_back)) }
                Text(open.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton({ vm.toggleSubscription(open) }) {
                    Text(stringResource(if (vm.isSubscribed(open)) R.string.online_unsubscribe else R.string.online_subscribe))
                }
            }
            Results(vm.episodes, stringResource(R.string.online_nothing), Modifier.weight(1f)) { tracks ->
                itemsIndexed(tracks) { index, track -> TrackRow(track, onClick = { vm.play(tracks, index) }) }
            }
        }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        SearchField(query, { query = it }, stringResource(R.string.online_search_podcasts), paste = { vm.openFeed(it) }) {
            vm.searchPodcasts(query)
        }
        val shown = if (vm.podcastResults.items.isEmpty() && !vm.podcastResults.busy && !vm.podcastResults.failed) {
            Page(vm.podcasts)
        } else {
            vm.podcastResults
        }
        if (shown !== vm.podcastResults && vm.podcasts.isNotEmpty()) {
            Text(
                stringResource(R.string.online_subscribed),
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Results(shown, stringResource(R.string.online_podcasts_empty), Modifier.weight(1f)) { podcasts ->
            items(podcasts) { podcast ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.open(podcast) }.heightIn(min = 64.dp)
                        .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(podcast.artworkUrl?.let(Uri::parse), Modifier.size(52.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(podcast.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            podcast.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (vm.isSubscribed(podcast)) {
                        Icon(Icons.Filled.Star, stringResource(R.string.online_subscribed), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun Link(vm: OnlineViewModel) {
    var address by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.online_link_help))
        OutlinedTextField(
            address, { address = it; vm.linkEdited() },
            Modifier.fillMaxWidth().testTag("link_field"),
            label = { Text(stringResource(R.string.online_link_label)) },
            singleLine = true,
            isError = vm.linkFailed,
            supportingText = if (vm.linkFailed) {
                { Text(stringResource(R.string.online_link_failed)) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { vm.playLink(address) }),
        )
        Button({ vm.playLink(address) }, enabled = !vm.linkBusy) { Text(stringResource(R.string.online_play)) }
    }
}

@Composable
private fun SearchField(
    value: String,
    change: (String) -> Unit,
    label: String,
    paste: ((String) -> Unit)? = null,
    search: () -> Unit,
) {
    // The text lives here, not in the view model's flow, so fast typing is never overwritten.
    OutlinedTextField(
        value, change,
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            if (paste != null && value.trim().startsWith("http")) paste(value) else search()
        }),
        trailingIcon = {
            Row {
                if (value.isNotEmpty()) {
                    IconButton({ change("") }) { Icon(Icons.Filled.Close, stringResource(R.string.online_clear)) }
                }
                IconButton({ if (paste != null && value.trim().startsWith("http")) paste(value) else search() }) {
                    Icon(Icons.Filled.Search, stringResource(R.string.online_search))
                }
            }
        },
    )
}

@Composable
private fun <T> Results(
    page: Page<T>,
    empty: String,
    modifier: Modifier,
    content: androidx.compose.foundation.lazy.LazyListScope.(List<T>) -> Unit,
) {
    when {
        page.busy -> Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
        }
        page.failed -> Text(
            stringResource(R.string.online_failed) + page.message?.let { "\n$it" }.orEmpty(),
            modifier.padding(24.dp),
            color = MaterialTheme.colorScheme.error,
        )
        page.items.isEmpty() -> Text(empty, modifier.padding(24.dp))
        else -> LazyColumn(modifier.fillMaxWidth()) { content(page.items) }
    }
}

@Composable
private fun TrackRow(track: OnlineTrack, onClick: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 64.dp)
            .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(track.artworkUrl?.let(Uri::parse), Modifier.size(52.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (track.artist.isNotEmpty()) {
                Text(
                    track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}
