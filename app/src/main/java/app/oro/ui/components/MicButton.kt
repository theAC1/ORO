package app.oro.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.oro.R
import app.oro.transcript.UiState
import app.oro.ui.OroIcons
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroEasing

private const val MORPH_MS = 220

/**
 * The hero mic button: gold circle that breathes when ready, morphs to a
 * stop square while recording (halos + glow follow the voice), and shows a
 * rotating gold arc while the model loads.
 */
@Composable
fun MicButton(
    state: UiState,
    motion: RecordingMotion,
    reducedMotion: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalOroColors.current
    val recording = state == UiState.Recording
    val loading = state == UiState.LoadingModel || state == UiState.Finalizing
    val failed = state is UiState.Failed
    val tappable = state == UiState.Ready || recording

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && tappable) 0.93f else 1f,
        animationSpec = tween(160, easing = OroEasing.press),
        label = "micPress",
    )

    val breath = if (state == UiState.Ready && !reducedMotion) breathingScale() else 1f

    val (haloAScale, haloAAlpha, haloBScale, haloBAlpha) = if (recording) {
        if (reducedMotion) {
            listOf(1f, 0.22f, 1.10f, 0.10f)
        } else {
            listOf(
                1f + motion.r * 0.42f,
                0.10f + motion.r * 0.38f,
                1.10f + motion.r2 * 0.85f,
                0.05f + motion.r2 * 0.22f,
            )
        }
    } else {
        listOf(1f, 0f, 1f, 0f)
    }

    Box(modifier = modifier.size(118.dp), contentAlignment = Alignment.Center) {
        // Voice-reactive glow behind everything.
        if (!loading && !failed) {
            val glowAlpha = if (recording) 0.22f + motion.r * 0.30f else 0.22f
            val glowRadius = if (recording) 1.25f + motion.r * 0.35f else 1.25f
            Canvas(modifier = Modifier.size(118.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.gold.copy(alpha = glowAlpha), Color.Transparent),
                        center = center,
                        radius = 46.dp.toPx() * glowRadius,
                    ),
                    radius = 46.dp.toPx() * glowRadius,
                    center = center,
                )
            }
        }

        Halo(scale = haloAScale, alpha = haloAAlpha, strokeWidth = 1.5.dp)
        Halo(scale = haloBScale, alpha = haloBAlpha, strokeWidth = 1.dp)

        val stopLabel = stringResource(R.string.stop)
        val recordLabel = stringResource(R.string.record)
        Box(
            modifier = Modifier
                .size(92.dp)
                .graphicsLayer {
                    val scale = pressScale * breath
                    scaleX = scale
                    scaleY = scale
                }
                .background(
                    color = when {
                        loading || failed -> Color.Transparent
                        else -> colors.gold
                    },
                    shape = CircleShape,
                )
                .then(
                    if (loading || failed) {
                        Modifier.border(2.dp, colors.hair, CircleShape)
                    } else {
                        Modifier
                    },
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = tappable,
                    onClick = onTap,
                )
                .semantics {
                    contentDescription = if (recording) stopLabel else recordLabel
                },
            contentAlignment = Alignment.Center,
        ) {
            if (state == UiState.LoadingModel && !reducedMotion) {
                LoadingArc()
            }
            AnimatedContent(
                targetState = recording,
                transitionSpec = {
                    (fadeIn(tween(MORPH_MS)) + scaleIn(tween(MORPH_MS), initialScale = 0.5f))
                        .togetherWith(fadeOut(tween(MORPH_MS)) + scaleOut(tween(MORPH_MS), targetScale = 0.5f))
                },
                label = "micMorph",
            ) { isRecording ->
                if (isRecording) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .background(colors.ink, RoundedCornerShape(8.dp)),
                    )
                } else {
                    Icon(
                        imageVector = OroIcons.Mic,
                        contentDescription = null,
                        tint = if (loading || failed) colors.faint else colors.ink,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Halo(scale: Float, alpha: Float, strokeWidth: androidx.compose.ui.unit.Dp) {
    val colors = LocalOroColors.current
    if (alpha <= 0f) return
    Box(
        modifier = Modifier
            .size(92.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .border(strokeWidth, colors.goldLine, CircleShape),
    )
}

@Composable
private fun breathingScale(): Float {
    val transition = rememberInfiniteTransition(label = "breath")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.014f,
        animationSpec = infiniteRepeatable(tween(2300), RepeatMode.Reverse),
        label = "breathScale",
    )
    return scale
}

@Composable
private fun LoadingArc() {
    val colors = LocalOroColors.current
    val transition = rememberInfiniteTransition(label = "loadingArc")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "arcRotation",
    )
    Canvas(modifier = Modifier.size(92.dp)) {
        drawArc(
            color = colors.goldLine,
            startAngle = rotation,
            sweepAngle = 80f,
            useCenter = false,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}
