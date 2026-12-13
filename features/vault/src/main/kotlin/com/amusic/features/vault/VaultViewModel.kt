package com.amusic.features.vault

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amusic.core.audio.PlayerController
import com.amusic.core.common.LockType
import com.amusic.core.common.Song
import com.amusic.core.common.normalizeForSearch
import com.amusic.data.Attempt
import com.amusic.data.LibraryRepository
import com.amusic.data.VaultLock
import com.amusic.data.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val lock: VaultLock,
    private val vault: VaultRepository,
    library: LibraryRepository,
    private val player: PlayerController,
) : ViewModel() {
    /** The vault is open only while this is true; it is never saved. */
    var unlocked by mutableStateOf(false)
        private set
    var lockType by mutableStateOf(lock.type)
        private set
    var failures by mutableStateOf(0)
        private set
    var waitingUntil by mutableStateOf(lock.waitingUntil())
        private set
    var busy by mutableStateOf(false)
        private set

    val songs: StateFlow<List<Song>> = vault.songs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Songs that could still be moved in. */
    val candidates: StateFlow<List<Song>> = library.songs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setLock(type: LockType, secret: String) {
        viewModelScope.launch {
            busy = true
            withContext(Dispatchers.Default) { lock.set(type, secret) }
            lockType = lock.type
            failures = 0
            waitingUntil = 0
            unlocked = true
            busy = false
        }
    }

    fun tryUnlock(secret: String) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val result = withContext(Dispatchers.Default) { lock.verify(secret) }
            when (result) {
                Attempt.Right -> {
                    failures = 0
                    waitingUntil = 0
                    unlocked = true
                }
                is Attempt.Wrong -> failures = result.failures
                is Attempt.Waiting -> waitingUntil = result.untilMs
            }
            busy = false
        }
    }

    fun lockNow() {
        unlocked = false
        failures = 0
    }

    fun play(list: List<Song>, index: Int) = player.play(list, index)

    fun add(ids: List<Long>) {
        viewModelScope.launch { vault.add(ids) }
    }

    fun remove(ids: List<Long>) {
        viewModelScope.launch { vault.remove(ids) }
    }

    fun filter(list: List<Song>, query: String): List<Song> {
        val q = normalizeForSearch(query)
        if (q.isEmpty()) return list
        return list.filter { q in normalizeForSearch(it.title) || q in normalizeForSearch(it.artist) }
    }
}
