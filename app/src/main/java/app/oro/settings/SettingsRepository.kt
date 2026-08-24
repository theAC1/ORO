package app.oro.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.oro.asr.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "oro_settings")

/** Local-only settings persistence (DataStore). No cloud, obviously. */
class SettingsRepository private constructor(private val context: Context) {

    val settings: Flow<OroSettings> = context.settingsStore.data.map { prefs ->
        OroSettings(
            themeMode = prefs[THEME]?.toEnum<ThemeMode>() ?: ThemeMode.SYSTEM,
            defaultLanguage = prefs[LANGUAGE]?.toEnum<Language>() ?: Language.GERMAN,
            autoCopy = prefs[AUTO_COPY] ?: true,
            pauseSensitivity = prefs[PAUSE]?.toEnum<PauseSensitivity>() ?: PauseSensitivity.BALANCED,
            fillerFilter = prefs[FILLER] ?: false,
            privacyScreen = prefs[PRIVACY] ?: false,
        )
    }

    suspend fun update(settings: OroSettings) {
        context.settingsStore.edit { prefs ->
            prefs[THEME] = settings.themeMode.name
            prefs[LANGUAGE] = settings.defaultLanguage.name
            prefs[AUTO_COPY] = settings.autoCopy
            prefs[PAUSE] = settings.pauseSensitivity.name
            prefs[FILLER] = settings.fillerFilter
            prefs[PRIVACY] = settings.privacyScreen
        }
    }

    companion object {
        private val THEME = stringPreferencesKey("theme_mode")
        private val LANGUAGE = stringPreferencesKey("default_language")
        private val AUTO_COPY = booleanPreferencesKey("auto_copy")
        private val PAUSE = stringPreferencesKey("pause_sensitivity")
        private val FILLER = booleanPreferencesKey("filler_filter")
        private val PRIVACY = booleanPreferencesKey("privacy_screen")

        @Volatile
        private var instance: SettingsRepository? = null

        fun get(context: Context): SettingsRepository =
            instance ?: synchronized(this) {
                instance ?: SettingsRepository(context.applicationContext).also { instance = it }
            }
    }
}

private inline fun <reified T : Enum<T>> String.toEnum(): T? =
    enumValues<T>().firstOrNull { it.name == this }
