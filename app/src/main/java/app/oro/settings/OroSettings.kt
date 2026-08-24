package app.oro.settings

import app.oro.asr.Language

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** VAD silence threshold presets (seconds of silence that close a segment). */
enum class PauseSensitivity(val minSilenceSec: Float) {
    FAST(0.3f),
    BALANCED(0.45f),
    PATIENT(0.7f),
}

data class OroSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultLanguage: Language = Language.GERMAN,
    val autoCopy: Boolean = true,
    val pauseSensitivity: PauseSensitivity = PauseSensitivity.BALANCED,
    val fillerFilter: Boolean = false,
    val privacyScreen: Boolean = false,
)
