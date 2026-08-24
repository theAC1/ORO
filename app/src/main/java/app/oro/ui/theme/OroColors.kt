package app.oro.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Design tokens from docs/design_handoff_oro_screen/README.md ("Design Tokens").
 * Dark is the brand default; light mirrors it.
 */
@Immutable
data class OroColors(
    val bg: Color,
    val sur: Color,
    val sur2: Color,
    val tx: Color,
    val dim: Color,
    val faint: Color,
    val hair: Color,
    val gold: Color,
    val goldTx: Color,
    val goldLine: Color,
    val goldSoft: Color,
    val ink: Color,
    val err: Color,
    val tickIdle: Color,
    val isDark: Boolean,
)

val OroDark = OroColors(
    bg = Color(0xFF1C1B1F),
    sur = Color(0xFF232228),
    sur2 = Color(0xFF2B2A31),
    tx = Color(0xFFEDE8DB),
    dim = Color(0xFFEDE8DB).copy(alpha = 0.55f),
    faint = Color(0xFFEDE8DB).copy(alpha = 0.32f),
    hair = Color(0xFFEBE2C8).copy(alpha = 0.10f),
    gold = Color(0xFFE6C24C),
    goldTx = Color(0xFFE6C24C),
    goldLine = Color(0xFFE6C24C),
    goldSoft = Color(0xFFE6C24C).copy(alpha = 0.35f),
    ink = Color(0xFF241D0B),
    err = Color(0xFFE08A73),
    tickIdle = Color(0xFFEDE8DB).copy(alpha = 0.16f),
    isDark = true,
)

val OroLight = OroColors(
    bg = Color(0xFFF6F2E8),
    sur = Color(0xFFFDFBF4),
    sur2 = Color(0xFFFFFFFF),
    tx = Color(0xFF1F1D18),
    dim = Color(0xFF1F1D18).copy(alpha = 0.58f),
    faint = Color(0xFF1F1D18).copy(alpha = 0.36f),
    hair = Color(0xFF1C1B1F).copy(alpha = 0.12f),
    gold = Color(0xFFE6C24C),
    goldTx = Color(0xFF8F7215),
    goldLine = Color(0xFFC09A26),
    goldSoft = Color(0xFFB28D20).copy(alpha = 0.40f),
    ink = Color(0xFF241D0B),
    err = Color(0xFFB4543C),
    tickIdle = Color(0xFF1F1D18).copy(alpha = 0.18f),
    isDark = false,
)

val LocalOroColors = staticCompositionLocalOf { OroDark }
