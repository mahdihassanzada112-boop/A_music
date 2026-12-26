package com.amusic.data

import com.amusic.core.common.backupKey
import com.amusic.core.database.FavoriteEntity
import com.amusic.core.database.LibraryDao
import com.amusic.core.database.PlayHistoryEntity
import com.amusic.core.database.PlaylistEntity
import com.amusic.core.database.SongDao
import com.amusic.core.database.SongEntity
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray
import org.json.JSONObject

/** How much a restore brought back. */
data class RestoreResult(val favorites: Int, val playlists: Int, val songsInPlaylists: Int, val plays: Int)

/**
 * Playlists, favorites and play counts as a text file the listener keeps, and the way back.
 * A song is found again by title, artist and length (see [backupKey]) and, failing that, by id.
 * Restoring adds to what is there: nothing is deleted or replaced.
 */
@Singleton
class BackupRepository @Inject constructor(
    private val songDao: SongDao,
    private val libraryDao: LibraryDao,
) {
    suspend fun export(): String {
        val songs = songDao.all().associateBy { it.id }
        fun ref(id: Long): JSONObject? = songs[id]?.let {
            JSONObject().put("id", it.id).put("title", it.title).put("artist", it.artist).put("ms", it.durationMs)
        }
        val favorites = JSONArray()
        libraryDao.allFavorites().forEach { fav ->
            ref(fav.songId)?.let { favorites.put(JSONObject().put("song", it).put("at", fav.addedAt)) }
        }
        val entries = libraryDao.allPlaylistSongs().groupBy { it.playlistId }
        val playlists = JSONArray()
        libraryDao.allPlaylists().forEach { playlist ->
            val list = JSONArray()
            entries[playlist.id].orEmpty().sortedBy { it.position }.forEach { entry -> ref(entry.songId)?.let(list::put) }
            playlists.put(JSONObject().put("name", playlist.name).put("at", playlist.createdAt).put("songs", list))
        }
        val history = JSONArray()
        libraryDao.allHistory().forEach { item ->
            ref(item.songId)?.let {
                history.put(
                    JSONObject().put("song", it).put("last", item.lastPlayedAt).put("count", item.playCount),
                )
            }
        }
        return JSONObject()
            .put("app", "A-Music").put("version", 1)
            .put("favorites", favorites).put("playlists", playlists).put("history", history)
            .toString(1)
    }

    /** Throws [IllegalArgumentException] when [text] is not a backup of this app. */
    suspend fun restore(text: String): RestoreResult {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a backup file", e)
        }
        require(root.optString("app") == "A-Music") { "Not a backup file" }

        val all = songDao.all()
        val byId = all.associateBy { it.id }
        val byKey = HashMap<String, SongEntity>()
        all.forEach { byKey.putIfAbsent(backupKey(it.title, it.artist, it.durationMs), it) }
        fun find(ref: JSONObject?): Long? {
            ref ?: return null
            val title = ref.optString("title")
            val artist = ref.optString("artist")
            byKey[backupKey(title, artist, ref.optLong("ms"))]?.let { return it.id }
            return byId[ref.optLong("id", -1)]?.takeIf { it.title == title }?.id
        }

        var favoriteCount = 0
        val have = libraryDao.allFavorites().mapTo(HashSet()) { it.songId }
        val newFavorites = mutableListOf<FavoriteEntity>()
        root.optJSONArray("favorites")?.objects()?.forEach { item ->
            val id = find(item.optJSONObject("song")) ?: return@forEach
            if (have.add(id)) {
                newFavorites += FavoriteEntity(id, item.optLong("at", System.currentTimeMillis()))
                favoriteCount++
            }
        }
        if (newFavorites.isNotEmpty()) libraryDao.addFavorites(newFavorites)

        var playlistCount = 0
        var songCount = 0
        val existing = libraryDao.allPlaylists().associateBy { it.name }.toMutableMap()
        val inLists = libraryDao.allPlaylistSongs().groupBy { it.playlistId }
            .mapValues { (_, v) -> v.mapTo(HashSet()) { it.songId } }
        root.optJSONArray("playlists")?.objects()?.forEach { item ->
            val name = item.optString("name").trim()
            if (name.isEmpty()) return@forEach
            val playlist = existing[name] ?: PlaylistEntity(
                id = 0, name = name, createdAt = item.optLong("at", System.currentTimeMillis()),
            ).let { it.copy(id = libraryDao.insertPlaylist(it)) }.also {
                existing[name] = it
                playlistCount++
            }
            val present = inLists[playlist.id] ?: HashSet()
            val ids = item.optJSONArray("songs")?.objects()?.mapNotNull { find(it) }.orEmpty()
                .filter { present.add(it) }
            if (ids.isNotEmpty()) {
                libraryDao.appendToPlaylist(playlist.id, ids)
                songCount += ids.size
            }
        }

        var plays = 0
        val history = libraryDao.allHistory().associateBy { it.songId }.toMutableMap()
        val merged = mutableListOf<PlayHistoryEntity>()
        root.optJSONArray("history")?.objects()?.forEach { item ->
            val id = find(item.optJSONObject("song")) ?: return@forEach
            val old = history[id]
            val entry = PlayHistoryEntity(
                id,
                maxOf(old?.lastPlayedAt ?: 0, item.optLong("last")),
                maxOf(old?.playCount ?: 0, item.optInt("count")),
            )
            history[id] = entry
            merged += entry
            plays++
        }
        if (merged.isNotEmpty()) libraryDao.upsertHistory(merged)
        return RestoreResult(favoriteCount, playlistCount, songCount, plays)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }
}
