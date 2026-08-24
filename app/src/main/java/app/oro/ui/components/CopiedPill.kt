package app.oro.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroEasing
import app.oro.ui.theme.OroFonts

/**
 * Floating "copied" confirmation pill: slides up with slight overshoot,
 * gold check draws itself in 450ms, auto-hides (caller clears state).
 */
@Composable
fun CopiedPill(text: String?, modifier: Modifier = Modifier) {
    val colors = LocalOroColors.current
    AnimatedVisibility(
        visible = text != null,
        enter = slideInVertically(tween(300, easing = OroEasing.pillOvershoot)) { it / 2 } +
            fadeIn(tween(300)),
        exit = slideOutVertically(tween(200)) { it / 3 } + fadeOut(tween(200)),
        modifier = modifier,
    ) {
        // Keep the last non-null text so the exit animation doesn't blank out.
        var shown by remember { androidx.compose.runtime.mutableStateOf("") }
        if (text != null) shown = text
        Row(
            modifier = Modifier
                .shadow(14.dp, RoundedCornerShape(999.dp), spotColor = colors.bg)
                .background(colors.sur2, RoundedCornerShape(999.dp))
                .border(1.dp, colors.hair, RoundedCornerShape(999.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DrawnCheck()
            Text(
                text = shown,
                fontFamily = OroFonts.sans,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = colors.tx,
            )
        }
    }
}

/** Gold check that draws along its stroke (450ms). */
@Composable
private fun DrawnCheck() {
    val colors = LocalOroColors.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(450))
    }
    Canvas(modifier = Modifier.size(15.dp)) {
        val scale = size.width / 16f
        val path = Path().apply {
            moveTo(2.5f * scale, 8.5f * scale)
            relativeLineTo(3.8f * scale, 3.6f * scale)
            lineTo(13.5f * scale, 4f * scale)
        }
        val measure = PathMeasure()
        measure.setPath(path, false)
        val partial = Path()
        measure.getSegment(0f, measure.length * progress.value, partial, true)
        drawPath(
            path = partial,
            color = colors.goldLine,
            style = Stroke(
                width = 1.8f * scale,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
