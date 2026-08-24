package app.oro.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

private const val THEME_TRANSITION_MS = 350

@Composable
fun OroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val target = if (darkTheme) OroDark else OroLight

    // Handoff: theme switches transition surfaces/colors over 350ms.
    val animated = target.copy(
        bg = animateThemeColor(target.bg),
        sur = animateThemeColor(target.sur),
        sur2 = animateThemeColor(target.sur2),
        tx = animateThemeColor(target.tx),
        dim = animateThemeColor(target.dim),
        faint = animateThemeColor(target.faint),
        hair = animateThemeColor(target.hair),
        goldTx = animateThemeColor(target.goldTx),
        goldLine = animateThemeColor(target.goldLine),
        goldSoft = animateThemeColor(target.goldSoft),
        err = animateThemeColor(target.err),
        tickIdle = animateThemeColor(target.tickIdle),
    )

    val scheme = if (target.isDark) {
        darkColorScheme(
            primary = target.gold,
            onPrimary = target.ink,
            background = target.bg,
            onBackground = target.tx,
            surface = target.sur,
            onSurface = target.tx,
            error = target.err,
        )
    } else {
        lightColorScheme(
            primary = target.gold,
            onPrimary = target.ink,
            background = target.bg,
            onBackground = target.tx,
            surface = target.sur,
            onSurface = target.tx,
            error = target.err,
        )
    }

    CompositionLocalProvider(LocalOroColors provides animated) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
private fun animateThemeColor(target: Color): Color {
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = tween(THEME_TRANSITION_MS),
        label = "themeColor",
    )
    return color
}
