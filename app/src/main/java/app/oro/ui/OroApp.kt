package app.oro.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import app.oro.settings.OroSettings
import app.oro.settings.SettingsRepository
import app.oro.settings.ThemeMode
import app.oro.transcript.TranscriptionController
import app.oro.ui.theme.OroTheme
import kotlinx.coroutines.launch

@Composable
fun OroApp() {
    val context = LocalContext.current
    val repository = remember { SettingsRepository.get(context) }
    val settings by repository.settings.collectAsState(initial = OroSettings())
    val scope = rememberCoroutineScope()

    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    OroTheme(darkTheme = darkTheme) {
        val controller: TranscriptionController =
            viewModel(factory = TranscriptionController.factory(context))
        RecordScreen(
            controller = controller,
            settings = settings,
            onUpdateSettings = { updated -> scope.launch { repository.update(updated) } },
        )
    }
}
