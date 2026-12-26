package com.amusic.features.settings

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amusic.core.audio.SleepTimer
import com.amusic.core.common.OrientationMode
import com.amusic.core.common.ThemeMode
import com.amusic.core.storage.SettingsRepository
import com.amusic.data.BackupRepository
import com.amusic.data.RestoreResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val sleepTimer: SleepTimer,
    private val backup: BackupRepository,
) : ViewModel() {
    val themeMode = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)
    val orientation = settings.orientationMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrientationMode.AUTO)

    /** Whole minutes left, rounded up, or null when the timer is off. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val sleepMinutesLeft = sleepTimer.endsAt.flatMapLatest { end ->
        flow {
            if (end == null) emit(null)
            while (end != null) {
                val left = (end - SystemClock.elapsedRealtime()).coerceAtLeast(0)
                emit(((left + 59_999) / 60_000).toInt())
                delay(1_000)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setSleepTimer(minutes: Int?) {
        if (minutes == null) sleepTimer.cancel() else sleepTimer.start(minutes)
    }

    fun setOrientation(mode: OrientationMode) {
        viewModelScope.launch { settings.setOrientationMode(mode) }
    }

    /** The backup text, or null when it could not be made. */
    suspend fun makeBackup(): String? = runCatching { backup.export() }.getOrNull()

    /** What came back, or null when [text] is not a backup of this app. */
    suspend fun restoreBackup(text: String): RestoreResult? = runCatching { backup.restore(text) }.getOrNull()
}
