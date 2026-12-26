package com.amusic.features.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amusic.core.common.OrientationMode
import com.amusic.core.common.ThemeMode
import com.amusic.core.design.ScreenScaffold
import com.amusic.core.design.UiPrefs
import com.amusic.core.theming.LocalPlayerTheme
import com.amusic.core.theming.R as ThemingR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Dialog { SLEEP, PLAYBACK, LANGUAGE, ABOUT }

/** Rounded groups of rows: an icon, a name, the current value and an arrow. */
@Composable
fun SettingsScreen(
    onOpenThemes: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenVault: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val mode by viewModel.themeMode.collectAsStateWithLifecycle()
    val orientation by viewModel.orientation.collectAsStateWithLifecycle()
    val sleep by viewModel.sleepMinutesLeft.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<Dialog?>(null) }
    val context = LocalContext.current
    UiPrefs.load(context)
    // An empty tag means "follow the system language".
    val language = AppCompatDelegate.getApplicationLocales()[0]?.language.orEmpty()
    val languages = listOf(
        "" to stringResource(R.string.settings_follow_system),
        "fa" to "فارسی",
        "en" to "English",
    )
    val modeName = stringResource(
        when (mode) {
            ThemeMode.SYSTEM -> R.string.settings_follow_system
            ThemeMode.LIGHT -> R.string.settings_light
            ThemeMode.DARK -> R.string.settings_dark
        },
    )
    val sleepName = sleep?.let { stringResource(ThemingR.string.sleep_left, it) }
        ?: stringResource(ThemingR.string.state_off)

    val scope = rememberCoroutineScope()
    val toast = { message: Int -> Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val text = viewModel.makeBackup()
            val saved = text != null && withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null
                }.getOrDefault(false)
            }
            toast(if (saved) R.string.settings_backup_saved else R.string.settings_backup_failed)
        }
    }
    val restoreBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) } }.getOrNull()
            }
            val result = text?.let { viewModel.restoreBackup(it) }
            if (result == null) {
                toast(R.string.settings_backup_failed)
            } else {
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.settings_backup_restored,
                        result.favorites, result.playlists, result.songsInPlaylists,
                    ),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    ScreenScaffold(stringResource(R.string.settings_title)) {
        Group {
            Item(
                R.drawable.ic_settings_skin, stringResource(R.string.themes_title),
                "${stringResource(LocalPlayerTheme.current.name)} / $modeName", onOpenThemes,
            )
            Item(R.drawable.ic_settings_studio, stringResource(ThemingR.string.player_studio), onClick = onOpenStudio)
            Item(
                R.drawable.ic_settings_layout, stringResource(ThemingR.string.layout_customize),
                onClick = onOpenLayoutEditor,
            )
            Item(R.drawable.ic_settings_vault, stringResource(R.string.settings_vault), onClick = onOpenVault)
            Item(
                R.drawable.ic_settings_playback, stringResource(R.string.settings_online_tab),
                stringResource(if (UiPrefs.showOnline) ThemingR.string.state_on else ThemingR.string.state_off),
            ) { UiPrefs.setShowOnline(context, !UiPrefs.showOnline) }
            Item(R.drawable.ic_settings_sleep, stringResource(ThemingR.string.sleep_timer), sleepName) {
                dialog = Dialog.SLEEP
            }
        }
        Group {
            Item(
                R.drawable.ic_settings_equalizer, stringResource(ThemingR.string.player_equalizer),
                onClick = onOpenEqualizer,
            )
            Item(R.drawable.ic_settings_playback, stringResource(R.string.settings_playback)) {
                dialog = Dialog.PLAYBACK
            }
            Item(R.drawable.ic_settings_keep_playing, stringResource(R.string.settings_keep_playing)) {
                context.openSystem(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
            Item(R.drawable.ic_settings_notifications, stringResource(R.string.settings_notifications)) {
                context.openSystem(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
            Item(
                R.drawable.ic_settings_language, stringResource(R.string.settings_language),
                languages.firstOrNull { it.first == language }?.second.orEmpty(),
            ) { dialog = Dialog.LANGUAGE }
        }
        Group {
            Item(R.drawable.ic_settings_vault, stringResource(R.string.settings_backup_save)) {
                saveBackup.launch("a-music-backup.json")
            }
            Item(R.drawable.ic_settings_vault, stringResource(R.string.settings_backup_restore)) {
                restoreBackup.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }
        }
        Group {
            Item(R.drawable.ic_settings_about, stringResource(R.string.settings_about)) { dialog = Dialog.ABOUT }
        }
    }

    val close = { dialog = null }
    when (dialog) {
        Dialog.SLEEP -> Popup(close) {
            ChoiceGroup(
                title = stringResource(ThemingR.string.sleep_timer),
                options = listOf<Pair<Int?, String>>(null to stringResource(ThemingR.string.state_off)) +
                    listOf(15, 30, 45, 60).map { it to stringResource(ThemingR.string.sleep_minutes, it) },
                // A running timer counts down, so no choice stays marked.
                selected = if (sleep == null) null else -1,
                onSelect = { viewModel.setSleepTimer(it); close() },
            )
        }
        Dialog.PLAYBACK -> Popup(close) {
            ChoiceGroup(
                title = stringResource(R.string.settings_orientation),
                options = listOf(
                    OrientationMode.AUTO to stringResource(ThemingR.string.orientation_auto),
                    OrientationMode.PORTRAIT to stringResource(ThemingR.string.orientation_portrait),
                    OrientationMode.LANDSCAPE to stringResource(ThemingR.string.orientation_landscape),
                ),
                selected = orientation,
                onSelect = { viewModel.setOrientation(it); close() },
            )
        }
        Dialog.LANGUAGE -> Popup(close) {
            ChoiceGroup(
                title = stringResource(R.string.settings_language),
                options = languages,
                selected = language,
                onSelect = {
                    close()
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it))
                },
            )
        }
        Dialog.ABOUT -> Popup(close) {
            val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            Text("A-Music", style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.settings_version, version))
        }
        null -> Unit
    }
}

/** Some phones lack one of these system pages; then nothing happens. */
private fun Context.openSystem(intent: Intent) {
    runCatching { startActivity(intent) }
}

@Composable
private fun Popup(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.settings_close)) } },
    text = { Column(content = content) },
)

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
        .background(MaterialTheme.colorScheme.surfaceContainer).padding(vertical = 4.dp),
    content = content,
)

@Composable
private fun Item(@DrawableRes icon: Int, name: String, value: String = "", onClick: () -> Unit) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = quiet, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(name, Modifier.weight(1f))
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Text(value, style = MaterialTheme.typography.bodySmall, color = quiet)
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            painterResource(R.drawable.ic_settings_chevron), contentDescription = null,
            tint = quiet, modifier = Modifier.size(18.dp),
        )
    }
}
