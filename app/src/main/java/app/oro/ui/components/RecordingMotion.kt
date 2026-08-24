package app.oro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import androidx.compose.runtime.withFrameNanos

/**
 * Frame-driven values for the recording visuals, per the handoff's RMS
 * mapping: r smoothed with factor 0.22/frame, a lazier r2 with 0.07/frame,
 * and t (seconds) for the tick shimmer.
 */
@Immutable
data class RecordingMotion(val r: Float, val r2: Float, val t: Float)

@Composable
fun rememberRecordingMotion(level: Float, active: Boolean): State<RecordingMotion> {
    val target by rememberUpdatedState(level)
    val state = remember { mutableStateOf(RecordingMotion(0f, 0f, 0f)) }
    LaunchedEffect(active) {
        if (!active) {
            state.value = RecordingMotion(0f, 0f, 0f)
            return@LaunchedEffect
        }
        val startNanos = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now ->
                val previous = state.value
                val r = previous.r + (target - previous.r) * 0.22f
                val r2 = previous.r2 + (target - previous.r2) * 0.07f
                state.value = RecordingMotion(r, r2, (now - startNanos) / 1e9f)
            }
        }
    }
    return state
}

/**
 * Fixed geometry of the 29-tick level meter (2dp ticks, 5dp gaps).
 * Height enlarged from the handoff's 30dp on Juan's request (2026-08-24):
 * the meter should be more prominent and clearly voice-reactive.
 */
object TickMeterSpec {
    const val COUNT = 29
    val tickWidth = 2.dp
    val gap = 5.dp
    val width = tickWidth * COUNT + gap * (COUNT - 1)
    val height = 40.dp
    const val MIN_TICK_DP = 3f
    const val MAX_EXTRA_DP = 31f
}
