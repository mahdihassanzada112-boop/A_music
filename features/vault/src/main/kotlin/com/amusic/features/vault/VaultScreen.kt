package com.amusic.features.vault

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amusic.core.common.LockType
import com.amusic.core.common.Song
import com.amusic.core.design.SongRow
import kotlinx.coroutines.delay

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@Composable
fun VaultScreen(onBack: () -> Unit, viewModel: VaultViewModel = hiltViewModel()) {
    val context = LocalContext.current
    // No screenshots or screen recording, and no preview in the recent apps list, while this screen is up.
    DisposableEffect(Unit) {
        val window = context.activity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
    // Leaving the app closes the vault again.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) viewModel.lockNow() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    Column(Modifier.fillMaxSize().testTag("vault_screen")) {
        when {
            viewModel.unlocked -> Open(onBack, viewModel)
            viewModel.lockType == null -> Setup(onBack, viewModel)
            else -> Unlock(onBack, viewModel)
        }
    }
}

@Composable
private fun Header(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.vault_back))
        }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        actions()
    }
}

@Composable
private fun Setup(onBack: () -> Unit, vm: VaultViewModel) = SetLock(
    title = stringResource(R.string.vault_title),
    onBack = onBack,
    onDone = vm::setLock,
    busy = vm.busy,
)

/** Choose PIN or pattern, then type it twice. */
@Composable
private fun SetLock(title: String, onBack: () -> Unit, onDone: (LockType, String) -> Unit, busy: Boolean) {
    var type by remember { mutableStateOf<LockType?>(null) }
    var first by remember { mutableStateOf<String?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    Header(title, { if (type == null) onBack() else { type = null; first = null; mismatch = false } })
    Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val chosen = type
        if (chosen == null) {
            Text(stringResource(R.string.vault_intro), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.vault_warning),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Button({ type = LockType.PIN }, Modifier.fillMaxWidth().testTag("choose_pin")) {
                Text(stringResource(R.string.vault_use_pin))
            }
            Spacer(Modifier.height(8.dp))
            Button({ type = LockType.PATTERN }, Modifier.fillMaxWidth().testTag("choose_pattern")) {
                Text(stringResource(R.string.vault_use_pattern))
            }
        } else {
            Text(
                stringResource(
                    when {
                        first == null && chosen == LockType.PIN -> R.string.vault_new_pin
                        first == null -> R.string.vault_new_pattern
                        chosen == LockType.PIN -> R.string.vault_repeat_pin
                        else -> R.string.vault_repeat_pattern
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            if (mismatch) {
                Text(stringResource(R.string.vault_mismatch), color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))
            LockInput(chosen, enabled = !busy) { secret ->
                val before = first
                if (before == null) {
                    first = secret
                    mismatch = false
                } else if (before == secret) {
                    onDone(chosen, secret)
                } else {
                    first = null
                    mismatch = true
                }
            }
        }
    }
}

@Composable
private fun Unlock(onBack: () -> Unit, vm: VaultViewModel) {
    val type = vm.lockType ?: return
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(vm.waitingUntil) {
        while (vm.waitingUntil > System.currentTimeMillis()) {
            now = System.currentTimeMillis()
            delay(500)
        }
        now = System.currentTimeMillis()
    }
    val secondsLeft = ((vm.waitingUntil - now + 999) / 1000).coerceAtLeast(0)
    Header(stringResource(R.string.vault_title), onBack)
    Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (type == LockType.PIN) R.string.vault_enter_pin else R.string.vault_enter_pattern),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        when {
            secondsLeft > 0 -> Text(
                stringResource(R.string.vault_wait, secondsLeft.toInt()),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("vault_wait"),
            )
            vm.failures > 0 -> Text(
                stringResource(R.string.vault_wrong),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("vault_wrong"),
            )
        }
        Spacer(Modifier.height(16.dp))
        LockInput(type, enabled = secondsLeft == 0L && !vm.busy) { vm.tryUnlock(it) }
    }
}

@Composable
private fun Open(onBack: () -> Unit, vm: VaultViewModel) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(false) }
    var changing by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Song?>(null) }
    if (picking) {
        Picker(vm, onClose = { picking = false })
        return
    }
    if (changing) {
        SetLock(
            title = stringResource(R.string.vault_change_lock),
            onBack = { changing = false },
            onDone = { type, secret -> vm.setLock(type, secret); changing = false },
            busy = vm.busy,
        )
        return
    }
    Header(stringResource(R.string.vault_title), onBack) {
        IconButton({ picking = true }, Modifier.testTag("vault_add")) {
            Icon(Icons.Filled.Add, stringResource(R.string.vault_add))
        }
        IconButton({ vm.lockNow() }, Modifier.testTag("vault_lock_now")) {
            Icon(Icons.Filled.Lock, stringResource(R.string.vault_lock_now))
        }
    }
    TextButton({ changing = true }, Modifier.padding(horizontal = 8.dp)) {
        Text(stringResource(R.string.vault_change_lock))
    }
    if (songs.isEmpty()) {
        Text(stringResource(R.string.vault_empty), Modifier.padding(24.dp))
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                SongRow(
                    song,
                    onClick = { vm.play(songs, index) },
                    trailing = {
                        IconButton({ removing = song }) {
                            Icon(Icons.Filled.Close, stringResource(R.string.vault_remove))
                        }
                    },
                )
            }
        }
    }
    removing?.let { song ->
        AlertDialog(
            onDismissRequest = { removing = null },
            confirmButton = {
                TextButton({ vm.remove(listOf(song.id)); removing = null }) {
                    Text(stringResource(R.string.vault_remove))
                }
            },
            dismissButton = { TextButton({ removing = null }) { Text(stringResource(R.string.vault_cancel)) } },
            title = { Text(song.title, maxLines = 1) },
            text = { Text(stringResource(R.string.vault_remove_text)) },
        )
    }
}

@Composable
private fun Picker(vm: VaultViewModel, onClose: () -> Unit) {
    val all by vm.candidates.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val chosen = remember { mutableStateOf(setOf<Long>()) }
    val shown = vm.filter(all, query)
    Header(stringResource(R.string.vault_add), onClose) {
        TextButton(
            onClick = { vm.add(chosen.value.toList()); onClose() },
            enabled = chosen.value.isNotEmpty(),
            modifier = Modifier.testTag("vault_picker_done"),
        ) { Text(stringResource(R.string.vault_move, chosen.value.size)) }
    }
    OutlinedTextField(
        query,
        { query = it },
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        singleLine = true,
        label = { Text(stringResource(R.string.vault_search)) },
    )
    LazyColumn(Modifier.fillMaxSize()) {
        items(shown, key = { it.id }) { song ->
            val on = song.id in chosen.value
            SongRow(
                song,
                onClick = { chosen.value = if (on) chosen.value - song.id else chosen.value + song.id },
                selected = on,
                trailing = { Checkbox(on, null) },
            )
        }
    }
}
