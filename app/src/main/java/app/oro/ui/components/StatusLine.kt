package app.oro.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.oro.R
import app.oro.transcript.UiState
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroFonts
import java.util.Locale

/** Status line: 5dp dot + mono text; pulsing dot while working; retry on error. */
@Composable
fun StatusLine(
    state: UiState,
    elapsedSec: Int,
    hasText: Boolean,
    reducedMotion: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalOroColors.current

    val (text, textColor, dotColor) = when (state) {
        UiState.LoadingModel ->
            Triple(stringResource(R.string.status_loading), colors.goldTx, colors.goldTx)

        UiState.Recording ->
            Triple(
                stringResource(R.string.status_recording, formatElapsed(elapsedSec)),
                colors.goldTx,
                colors.goldTx,
            )

        UiState.Finalizing ->
            Triple(stringResource(R.string.status_finalizing), colors.goldTx, colors.goldTx)

        is UiState.Failed ->
            Triple(state.message, colors.err, colors.err)

        UiState.Ready ->
            if (hasText) {
                Triple(stringResource(R.string.status_done), colors.dim, colors.goldLine)
            } else {
                Triple(stringResource(R.string.status_ready), colors.dim, colors.dim)
            }
    }

    val pulsing = state == UiState.LoadingModel || state == UiState.Finalizing
    val dotAlpha = if (pulsing && !reducedMotion) pulseAlpha() else 1f

    Row(
        modifier = modifier.height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(5.dp)
                .graphicsLayer { alpha = dotAlpha }
                .background(dotColor, CircleShape),
        )
        Text(
            text = text,
            fontFamily = OroFonts.mono,
            fontSize = 11.5.sp,
            color = textColor,
        )
        if (state is UiState.Failed) {
            Text(
                text = stringResource(R.string.retry),
                fontFamily = OroFonts.mono,
                fontSize = 11.5.sp,
                color = colors.goldTx,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onRetry,
                ),
            )
        }
    }
}

private fun formatElapsed(seconds: Int): String =
    String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)

@Composable
private fun pulseAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "statusDot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "dotAlpha",
    )
    return alpha
}
