package app.oro.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.oro.R

/**
 * Typography per the design handoff: Source Serif 4 for the transcript
 * ("the words are the gold"), IBM Plex Sans for interface, IBM Plex Mono
 * for wordmark/status/meta. All bundled — no network dependency.
 */
object OroFonts {
    val serif = FontFamily(Font(R.font.source_serif4))

    val sans = FontFamily(
        Font(R.font.plex_sans, FontWeight.Normal),
        Font(R.font.plex_sans_medium, FontWeight.Medium),
        Font(R.font.plex_sans_semibold, FontWeight.SemiBold),
    )

    val mono = FontFamily(
        Font(R.font.plex_mono, FontWeight.Normal),
        Font(R.font.plex_mono_medium, FontWeight.Medium),
    )
}
