package com.amusic.features.video

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.amusic.core.common.VideoFormat
import com.amusic.core.common.VideoStyle
import com.amusic.core.theming.R as ThemingR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.amusic.core.design.CustomCovers
import com.amusic.core.design.BackgroundPhoto
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.ExperimentalMaterial3Api
import com.amusic.core.common.VideoClip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi

@Composable
fun VideoScreen(onBack: () -> Unit, viewModel: VideoViewModel = hiltViewModel()) {
    Column(Modifier.fillMaxSize().testTag("video_screen")) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(ThemingR.string.player_back)) }
            Text(stringResource(ThemingR.string.player_video), style = MaterialTheme.typography.titleLarge)
        }
        val source = viewModel.source
        when {
            source != null -> Content(source, viewModel)
            viewModel.noSong -> Text(stringResource(R.string.video_no_song), Modifier.padding(24.dp))
            else -> CircularProgressIndicator(Modifier.padding(24.dp))
        }
    }
}

@Composable
private fun Content(source: VideoSource, vm: VideoViewModel) {
    val options = vm.options
    val state = vm.export
    val working = state is ExportState.Working
    val scheme = MaterialTheme.colorScheme
    val clip = options.clip(source.song.durationMs)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Preview(source, options)

        Choices(
            VideoFormat.entries,
            options.format,
            !working,
            label = {
                stringResource(
                    when (it) {
                        VideoFormat.PORTRAIT -> R.string.video_portrait
                        VideoFormat.SQUARE -> R.string.video_square
                        VideoFormat.LANDSCAPE -> R.string.video_landscape
                    },
                )
            },
        ) { vm.change(options.copy(format = it)) }

        if (source.lyrics != null && options.lyrics) {
            Choices(
                VideoStyle.entries,
                options.style,
                !working,
                label = {
                    stringResource(
                        when (it) {
                            VideoStyle.PANEL -> R.string.video_style_panel
                            VideoStyle.GLASS -> R.string.video_style_glass
                            VideoStyle.CLEAN -> R.string.video_style_clean
                            VideoStyle.MINIMAL -> R.string.video_style_minimal
                            VideoStyle.CLASSIC -> R.string.video_style_classic
                        },
                    )
                },
            ) { vm.change(options.copy(style = it)) }
        }

        Choices(
            listOf(15, 30, 60, null, MANUAL_LENGTH),
            options.lengthSeconds,
            !working,
            label = {
                when (it) {
                    null -> stringResource(R.string.video_whole)
                    MANUAL_LENGTH -> stringResource(R.string.video_manual)
                    else -> stringResource(R.string.video_seconds, it)
                }
            },
        ) {
            // Choosing "manual" starts from the part that is shown now.
            vm.change(
                if (it == MANUAL_LENGTH) options.copy(lengthSeconds = it, startMs = clip.startMs, endMs = clip.endMs)
                else options.copy(lengthSeconds = it),
            )
        }

        if (options.manual) {
            ManualRange(clip, source.song.durationMs, !working) { start, end ->
                vm.change(options.copy(startMs = start, endMs = end))
            }
        } else if (clip.lengthMs < source.song.durationMs) {
            Column(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.video_range, time(clip.startMs), time(clip.endMs)))
                Slider(
                    value = clip.startMs.toFloat(),
                    onValueChange = { vm.change(options.copy(startMs = it.toLong())) },
                    valueRange = 0f..(source.song.durationMs - clip.lengthMs).toFloat(),
                    enabled = !working,
                )
            }
        }

        Toggle(
            stringResource(if (source.lyrics != null) R.string.video_lyrics else R.string.video_no_lyrics),
            options.lyrics && source.lyrics != null,
            !working && source.lyrics != null,
        ) { vm.change(options.copy(lyrics = it)) }
        Toggle(stringResource(R.string.video_studio), options.studio, !working) {
            vm.change(options.copy(studio = it))
        }

        Pictures(source, vm, !working)

        Export(vm, state)
        Box(Modifier.height(16.dp))
    }
}

/** The first frame of the video, drawn by the same code that makes it. */
@Composable
private fun Preview(source: VideoSource, options: VideoOptions) {
    val scheme = MaterialTheme.colorScheme
    val image by produceState<Bitmap?>(null, source, options, scheme) {
        delay(150) // a slider being dragged changes the options many times
        value = withContext(Dispatchers.Default) {
            val start = options.clip(source.song.durationMs).startMs
            source.renderer(options, scheme).render(start, 0f)
        }
    }
    val ratio = options.format.width.toFloat() / options.format.height
    Box(Modifier.height(300.dp).aspectRatio(ratio, matchHeightConstraintsFirst = ratio < 1.2f)) {
        image?.let {
            Image(it.asImageBitmap(), stringResource(R.string.video_preview), Modifier.fillMaxSize().testTag("video_preview"))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(
    all: List<T>,
    chosen: T,
    enabled: Boolean,
    label: @Composable (T) -> String,
    choose: (T) -> Unit,
) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    all.forEach { FilterChip(it == chosen, { choose(it) }, { Text(label(it)) }, enabled = enabled) }
}

@Composable
private fun Toggle(label: String, on: Boolean, enabled: Boolean, change: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(on, change, enabled = enabled)
    }

@Composable
private fun Export(vm: VideoViewModel, state: ExportState) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) vm.make(scheme) else vm.permissionRefused()
    }
    val start = {
        val needed = Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT < 29 &&
            ContextCompat.checkSelfPermission(context, needed) != PackageManager.PERMISSION_GRANTED
        ) {
            permission.launch(needed)
        } else {
            vm.make(scheme)
        }
    }
    if (state is ExportState.Working) {
        // The export stops if the screen turns off and the system closes the app.
        val view = LocalView.current
        DisposableEffect(view) {
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = false }
        }
        Text(stringResource(R.string.video_working, state.percent))
        LinearProgressIndicator({ state.percent / 100f }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.video_stay), style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = vm::cancel) { Text(stringResource(R.string.video_cancel)) }
        return
    }
    if (state is ExportState.Done) {
        Text(stringResource(R.string.video_saved))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { context.open(state.video) }) { Text(stringResource(R.string.video_open)) }
            OutlinedButton(onClick = { context.share(state.video) }) { Text(stringResource(R.string.video_share)) }
        }
    }
    if (state is ExportState.Failed) {
        Text(stringResource(R.string.video_failed), color = MaterialTheme.colorScheme.error)
    }
    Button(onClick = start, Modifier.fillMaxWidth()) { Text(stringResource(R.string.video_make)) }
}

private fun Context.open(video: Uri) {
    val view = Intent(Intent.ACTION_VIEW)
        .setDataAndType(video, "video/mp4")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        startActivity(view)
    } catch (e: ActivityNotFoundException) {
        share(video) // no video player installed
    }
}

private fun Context.share(video: Uri) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("video/mp4")
        .putExtra(Intent.EXTRA_STREAM, video)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(send, null))
}

private fun time(ms: Long) = "%d:%02d".format(ms / 60_000, ms / 1_000 % 60)

/** Change the cover of this album or the background picture, here and in the player. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Pictures(source: VideoSource, vm: VideoViewModel, enabled: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val options = vm.options
    val album = vm.albumId
    var failed by remember { mutableStateOf(false) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked != null && album != null) {
            scope.launch {
                failed = !CustomCovers.set(context, album, picked)
                vm.reload()
            }
        }
    }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked != null) {
            scope.launch {
                failed = !BackgroundPhoto.set(context, picked)
                vm.reload()
            }
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (album != null) {
                OutlinedButton({ coverPicker.launch("image/*") }, enabled = enabled) {
                    Text(stringResource(R.string.video_pick_cover))
                }
            }
            OutlinedButton({ backgroundPicker.launch("image/*") }, enabled = enabled) {
                Text(stringResource(R.string.video_pick_background))
            }
        }
        if (album != null && CustomCovers.has(context, album)) {
            TextButton(
                { scope.launch { CustomCovers.remove(context, album); vm.reload() } },
                enabled = enabled,
            ) { Text(stringResource(R.string.video_restore_cover)) }
        }
        if (source.photo != null) {
            Toggle(stringResource(R.string.video_use_background), options.photo, enabled) {
                vm.change(options.copy(photo = it))
            }
            TextButton(
                { scope.launch { BackgroundPhoto.remove(context); vm.reload() } },
                enabled = enabled,
            ) { Text(stringResource(R.string.video_remove_background)) }
        }
    }
    LaunchedEffect(failed) {
        if (failed) {
            Toast.makeText(context, R.string.video_picture_failed, Toast.LENGTH_LONG).show()
            failed = false
        }
    }
}

/** Start and end of the video set by hand: a two-handled slider and one-second nudges. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualRange(clip: VideoClip, durationMs: Long, enabled: Boolean, onChange: (Long, Long) -> Unit) {
    val duration = durationMs.coerceAtLeast(1_000)
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.video_range, time(clip.startMs), time(clip.endMs)))
        Text(stringResource(R.string.video_length, time(clip.lengthMs)))
        RangeSlider(
            value = clip.startMs.toFloat()..clip.endMs.toFloat(),
            onValueChange = { onChange(it.start.toLong(), it.endInclusive.toLong()) },
            valueRange = 0f..duration.toFloat(),
            enabled = enabled,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Row {
                TextButton({ onChange(clip.startMs - 1_000, clip.endMs) }, enabled = enabled) { Text("\u2212 1 s") }
                TextButton({ onChange(clip.startMs + 1_000, clip.endMs) }, enabled = enabled) { Text("+ 1 s") }
            }
            Row {
                TextButton({ onChange(clip.startMs, clip.endMs - 1_000) }, enabled = enabled) { Text("\u2212 1 s") }
                TextButton({ onChange(clip.startMs, clip.endMs + 1_000) }, enabled = enabled) { Text("+ 1 s") }
            }
        }
    }
}
