package app.oro.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import app.oro.ui.theme.LocalOroColors

/**
 * The 29-tick level meter. Idle: uniform 3dp ticks. Recording: gold ticks,
 * heights 3–26dp driven by the smoothed level with a centre falloff and a
 * gentle shimmer — "lebendig, nie hektisch" (formula from the handoff).
 */
@Composable
fun TickMeter(
    motion: RecordingMotion,
    active: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalOroColors.current
    val idleColor = colors.tickIdle
    val activeColor = colors.goldLine

    Canvas(modifier = modifier.size(TickMeterSpec.width, TickMeterSpec.height)) {
        val tickWidth = TickMeterSpec.tickWidth.toPx()
        val gap = TickMeterSpec.gap.toPx()
        val centreY = size.height / 2f
        val centreIndex = (TickMeterSpec.COUNT - 1) / 2f

        for (i in 0 until TickMeterSpec.COUNT) {
            val heightDp = if (!active) {
                TickMeterSpec.MIN_TICK_DP
            } else {
                val falloff =
                    0.35f + 0.65f * cos(min(1f, abs(i - centreIndex) / centreIndex) * (PI / 2).toFloat())
                // Voice level dominates; shimmer is only a gentle overlay
                // (0.65–1.0 instead of 0.3–1.0) so the meter visibly tracks
                // what is being said (field feedback, test 1).
                val shimmer = if (reducedMotion) {
                    1f
                } else {
                    0.65f + 0.35f * (0.5f + 0.5f * sin(motion.t * 5.4f + i * 0.9f)).pow(1.6f)
                }
                TickMeterSpec.MIN_TICK_DP +
                    TickMeterSpec.MAX_EXTRA_DP * min(1f, motion.r * shimmer * falloff * 1.6f)
            }
            val tickHeight = heightDp.dp.toPx()
            val x = i * (tickWidth + gap)
            drawRoundRect(
                color = if (active) activeColor else idleColor,
                topLeft = Offset(x, centreY - tickHeight / 2f),
                size = Size(tickWidth, tickHeight),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
        }
    }
}
