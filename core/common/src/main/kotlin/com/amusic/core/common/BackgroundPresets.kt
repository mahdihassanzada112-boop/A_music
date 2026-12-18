package com.amusic.core.common

import kotlin.random.Random

/** Ready-made combinations that ship with the app. */
enum class BuiltInPreset(val scene: BackgroundScene) {
    /** Artwork under a gradient mesh. */
    CONCERT(scene(BackgroundStyle.BLUR, BackgroundStyle.MESH)),
    NORTHERN_NIGHT(scene(BackgroundStyle.MESH, BackgroundStyle.AURORA, palette = BackgroundPalette.FOREST)),
    DEEP_WATER(scene(BackgroundStyle.AURORA, BackgroundStyle.WAVEFORM, palette = BackgroundPalette.OCEAN)),
    GALLERY(scene(BackgroundStyle.DYNAMIC)),
    CALM(scene(BackgroundStyle.SOLID)),
}

private fun scene(vararg styles: BackgroundStyle, palette: BackgroundPalette = BackgroundPalette.ARTWORK) =
    BackgroundScene(styles.map(BackgroundScene::defaultLayer), palette = palette)

/**
 * The scene for the next song, chosen from [pool] and never equal to [current] unless the
 * pool offers nothing else.
 */
fun nextScene(
    pool: List<BackgroundScene>,
    current: BackgroundScene,
    mode: AutoBackground,
    random: Random = Random,
): BackgroundScene {
    if (mode == AutoBackground.OFF || pool.isEmpty()) return current
    val others = pool.distinct().filter { it != current }
    if (others.isEmpty()) return current
    if (mode == AutoBackground.SHUFFLE) return others[random.nextInt(others.size)]
    val distinct = pool.distinct()
    return distinct[(distinct.indexOf(current) + 1) % distinct.size]
}

/**
 * The user's own presets rotate once at least two of them differ; until then the built-in
 * ones join in.
 */
fun rotationPool(saved: List<BackgroundScene>): List<BackgroundScene> =
    if (saved.distinct().size >= 2) saved else saved + BuiltInPreset.entries.map { it.scene }
