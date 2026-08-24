package app.oro.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Easing curves from the design handoff ("Interactions & Motion"). */
object OroEasing {
    val slide = CubicBezierEasing(0.3f, 0.8f, 0.3f, 1f)          // language pill, 280ms
    val press = CubicBezierEasing(0.3f, 0.8f, 0.4f, 1f)          // button press, 160ms
    val segment = CubicBezierEasing(0.22f, 0.8f, 0.3f, 1f)       // text rise, 340ms
    val pillOvershoot = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.15f) // copied pill, 300ms
}

/**
 * True when the user disabled system animations — the handoff's
 * "Reduced Motion" rules apply (no breathing, static caret/halos, no shimmer).
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}
