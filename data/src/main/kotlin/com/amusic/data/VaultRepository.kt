package com.amusic.data

import com.amusic.core.common.Song
import com.amusic.core.database.LibraryDao
import com.amusic.core.database.SongDao
import com.amusic.core.database.VaultEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Songs hidden from the rest of the app. The files themselves stay where they are. */
@Singleton
class VaultRepository @Inject constructor(
    private val songDao: SongDao,
    private val libraryDao: LibraryDao,
) {
    /** Newest first. */
    val songs: Flow<List<Song>> = combine(
        songDao.observeAll().map { list -> list.associateBy { it.id } },
        libraryDao.observeVaultIds(),
    ) { all, ids -> ids.mapNotNull { all[it]?.toSong() } }

    suspend fun add(songIds: List<Long>) {
        val now = System.currentTimeMillis()
        libraryDao.addToVault(songIds.map { VaultEntity(it, now) })
    }

    suspend fun remove(songIds: List<Long>) = libraryDao.removeFromVault(songIds)
}
