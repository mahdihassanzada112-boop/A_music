package com.amusic.core.theming

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val STEP_MS = 500L

/** Lyrics of the current song with their tools, or the ways to add them. */
@Composable
fun LyricsPanel(
    ui: PlayerUi,
    position: Position,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
    /** When set, the tools offer to hide the player's controls; [clean] says they are hidden. */
    clean: Boolean = false,
    onToggleClean: (() -> Unit)? = null,
) {
    val lyrics = ui.lyrics
    Column(modifier.testTag("lyrics_panel")) {
        if (lyrics == null) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.lyrics_none), textAlign = TextAlign.Center)
                Button(onClick = actions::findLyricsOnline) { Text(stringResource(R.string.lyrics_find_online)) }
                TextButton(onClick = actions::importLyrics) {
                    Text(stringResource(R.string.lyrics_import), color = LocalContentColor.current)
                }
                TextButton(onClick = actions::openVideoCreator) {
                    Text(stringResource(R.string.player_video), color = LocalContentColor.current)
                }
                TextButton(onClick = actions::editLyrics) {
                    Text(stringResource(R.string.lyrics_write), color = LocalContentColor.current)
                }
            }
        } else {
            LyricsText(lyrics, position, actions, Modifier.weight(1f).fillMaxWidth())
            LyricsTools(lyrics, actions, clean, onToggleClean)
        }
    }
}

@Composable
private fun LyricsText(lyrics: LyricsUi, position: Position, actions: PlayerActions, modifier: Modifier) {
    val style = LyricsStyleStore.current()
    // Without timing the lines cannot be followed, so every style falls back to the plain one.
    val shown = if (lyrics.parsed.synced) style else LyricsStyle.CLASSIC
    Box(modifier) {
        if (shown == LyricsStyle.GLOW) GlowBackground(Modifier.fillMaxSize())
        LyricsList(lyrics, position, actions, shown)
    }
}

@Composable
private fun LyricsList(lyrics: LyricsUi, position: Position, actions: PlayerActions, style: LyricsStyle) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val margin = maxHeight / 3
        val listState = remember(lyrics.parsed) { androidx.compose.foundation.lazy.LazyListState() }
        val active by remember(lyrics, position) {
            derivedStateOf { lyrics.parsed.activeIndex(position.value, lyrics.offsetMs) }
        }
        // After the listener scrolls by hand, following resumes a moment later.
        val dragged by listState.interactionSource.collectIsDraggedAsState()
        var held by remember(listState) { mutableStateOf(false) }
        LaunchedEffect(dragged) {
            if (dragged) {
                held = true
            } else if (held) {
                delay(3_000)
                held = false
            }
        }
        LaunchedEffect(listState, active, held, margin) {
            if (!held && lyrics.parsed.synced) listState.animateScrollToItem(active.coerceAtLeast(0))
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                top = if (lyrics.parsed.synced) margin else 8.dp,
                bottom = if (lyrics.parsed.synced) margin * 2 else 8.dp,
            ),
        ) {
            itemsIndexed(lyrics.parsed.lines) { index, line ->
                val current = index == active
                val time = line.timeMs
                val text = if (time != null && line.text.isEmpty()) "♪" else line.text
                val click = if (time == null) Modifier
                else Modifier.clickable { actions.seekTo((time + lyrics.offsetMs).coerceAtLeast(0)) }
                val content = LocalContentColor.current
                when (style) {
                    LyricsStyle.CLASSIC -> Text(
                        text,
                        Modifier.fillMaxWidth().then(click).semantics { selected = current }
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        // Each line takes its own direction, so mixed-language songs read correctly.
                        style = (if (current) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge)
                            .copy(textDirection = TextDirection.Content),
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            current -> MaterialTheme.colorScheme.primary
                            lyrics.parsed.synced -> content.copy(alpha = 0.6f)
                            else -> content
                        },
                        textAlign = TextAlign.Center,
                    )
                    LyricsStyle.BOLD -> {
                        val distance = kotlin.math.abs(index - active).coerceAtMost(3)
                        val alpha by animateFloatAsState(if (current) 1f else 0.3f, label = "alpha")
                        val blurRadius by animateDpAsState(if (current) 0.dp else (distance * 2).dp, label = "blur")
                        Text(
                            text,
                            Modifier.fillMaxWidth().then(click).semantics { selected = current }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                .blur(blurRadius, BlurredEdgeTreatment.Unbounded),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                textDirection = TextDirection.Content,
                                fontSize = 30.sp,
                                lineHeight = 36.sp,
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = content.copy(alpha = alpha),
                            textAlign = TextAlign.Start,
                        )
                    }
                    LyricsStyle.GLOW -> {
                        val alpha by animateFloatAsState(if (current) 1f else 0.35f, label = "alpha")
                        Text(
                            text,
                            Modifier.fillMaxWidth().then(click).semantics { selected = current }
                                .padding(horizontal = 20.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                            fontWeight = FontWeight.SemiBold,
                            color = content.copy(alpha = alpha),
                            textAlign = TextAlign.Start,
                        )
                    }
                    LyricsStyle.MARKER -> {
                        val start = time ?: 0L
                        val end = lyrics.parsed.lines.getOrNull(index + 1)?.timeMs
                            ?.coerceAtMost(start + 8_000) ?: (start + 4_000)
                        MarkerLine(
                            text, current, start, end, lyrics.offsetMs, position, content,
                            Modifier.fillMaxWidth().then(click).semantics { selected = current },
                        )
                    }
                }
            }
        }
    }
}

/** A line whose translucent marker runs across the text while it is sung. */
@Composable
private fun MarkerLine(
    text: String,
    current: Boolean,
    startMs: Long,
    endMs: Long,
    offsetMs: Long,
    position: Position,
    content: Color,
    modifier: Modifier,
) {
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    Box(modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
        Text(
            text,
            Modifier.drawBehind {
                val result = layout ?: return@drawBehind
                if (!current || result.lineCount == 0) return@drawBehind
                val span = (endMs - startMs).coerceAtLeast(1)
                val progress = ((position.value - offsetMs - startMs).toFloat() / span).coerceIn(0f, 1f)
                val rtl = result.getParagraphDirection(0) == ResolvedTextDirection.Rtl
                var widths = 0f
                for (i in 0 until result.lineCount) widths += result.getLineRight(i) - result.getLineLeft(i)
                var left = progress * widths
                val pad = 3.dp.toPx()
                for (i in 0 until result.lineCount) {
                    val lineLeft = result.getLineLeft(i)
                    val lineWidth = result.getLineRight(i) - lineLeft
                    val part = left.coerceAtMost(lineWidth)
                    if (part <= 0f) break
                    left -= part
                    val x = if (rtl) result.getLineRight(i) - part else lineLeft
                    drawRoundRect(
                        content.copy(alpha = 0.28f),
                        Offset(x - pad, result.getLineTop(i)),
                        Size(part + 2 * pad, result.getLineBottom(i) - result.getLineTop(i)),
                        CornerRadius(6.dp.toPx()),
                    )
                }
            },
            onTextLayout = { layout = it },
            style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
            fontWeight = FontWeight.Medium,
            color = content.copy(alpha = if (current) 1f else 0.75f),
        )
    }
}

/** Slow coloured light behind the lines. */
@Composable
private fun GlowBackground(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "glow")
    val a by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Reverse), label = "a",
    )
    val b by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(19_000, easing = LinearEasing), RepeatMode.Reverse), label = "b",
    )
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        fun blob(color: Color, x: Float, y: Float, r: Float) = drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.5f), Color.Transparent), Offset(x, y), r),
            r,
            Offset(x, y),
        )
        val w = size.width
        val h = size.height
        blob(colors.primary, w * (0.2f + 0.6f * a), h * (0.15f + 0.2f * b), w * 0.8f)
        blob(colors.tertiary, w * (0.9f - 0.6f * b), h * (0.6f + 0.3f * a), w * 0.9f)
        blob(colors.secondary, w * (0.3f + 0.4f * b), h * (0.9f - 0.2f * a), w * 0.7f)
    }
}

@Composable
private fun LyricsTools(lyrics: LyricsUi, actions: PlayerActions, clean: Boolean, onToggleClean: (() -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    val color = LocalContentColor.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (lyrics.parsed.synced) {
            TextButton(onClick = { actions.setLyricsOffset(lyrics.offsetMs - STEP_MS) }) {
                Text(stringResource(R.string.lyrics_earlier), color = color)
            }
            Text(
                stringResource(R.string.lyrics_offset, lyrics.offsetMs / 1_000f),
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = { actions.setLyricsOffset(lyrics.offsetMs + STEP_MS) }) {
                Text(stringResource(R.string.lyrics_later), color = color)
            }
        } else {
            Text(
                stringResource(R.string.lyrics_unsynced),
                Modifier.weight(1f).padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Box {
            IconButton(onClick = { open = true }) {
                Icon(Icons.Filled.MoreVert, stringResource(R.string.lyrics_options))
            }
            DropdownMenu(open, onDismissRequest = { open = false }) {
                @Composable
                fun item(label: Int, action: () -> Unit) = DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = { open = false; action() },
                )
                item(R.string.player_video, actions::openVideoCreator)
                if (onToggleClean != null) {
                    item(if (clean) R.string.lyrics_show_controls else R.string.lyrics_hide_controls, onToggleClean)
                }
                if (lyrics.parsed.synced) {
                    val chosen = LyricsStyleStore.current()
                    LyricsStyle.entries.forEach { style ->
                        DropdownMenuItem(
                            text = { Text((if (style == chosen) "✓ " else "") + stringResource(style.label)) },
                            onClick = { open = false; LyricsStyleStore.choose(style) },
                        )
                    }
                }
                item(R.string.lyrics_find_online, actions::findLyricsOnline)
                item(R.string.lyrics_edit, actions::editLyrics)
                item(R.string.lyrics_import, actions::importLyrics)
                if (lyrics.offsetMs != 0L) item(R.string.lyrics_reset_timing) { actions.setLyricsOffset(0) }
                item(R.string.lyrics_remove, actions::removeLyrics)
            }
        }
    }
}
