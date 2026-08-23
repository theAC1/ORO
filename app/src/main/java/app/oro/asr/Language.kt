package app.oro.asr

/** Languages supported by the bundled Canary-180m-flash model. */
enum class Language(val code: String, val label: String) {
    GERMAN("de", "DE"),
    ENGLISH("en", "EN"),
    FRENCH("fr", "FR"),
    SPANISH("es", "ES"),
}
