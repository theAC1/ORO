package app.oro.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.oro.R
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroEasing
import app.oro.ui.theme.OroFonts

private const val CARET_ID = "caret"
private const val SEGMENT_RISE_MS = 340

/**
 * The transcript card. Read-only with progressive segment animation and a
 * blinking gold caret while recording/finalizing; editable serif text field
 * otherwise; privacy placeholder when empty.
 */
@Composable
fun TranscriptCard(
    transcript: String,
    busy: Boolean,
    reducedMotion: Boolean,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalOroColors.current
    val borderColor by animateColorAsState(
        targetValue = if (busy) colors.goldSoft else colors.hair,
        animationSpec = tween(400),
        label = "cardBorder",
    )

    Box(
        modifier = modifier
            .background(colors.sur, RoundedCornerShape(26.dp))
            .border(1.dp, borderColor, RoundedCornerShape(26.dp))
            .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 30.dp),
    ) {
        when {
            transcript.isEmpty() && !busy -> PrivacyPlaceholder()
            busy -> LiveTranscript(transcript, reducedMotion)
            else -> EditableTranscript(transcript, onEdit)
        }

        if (transcript.isNotBlank()) {
            val words = transcript.trim().split(Regex("\\s+")).size
            Text(
                text = pluralStringResource(R.plurals.word_count, words, words),
                fontFamily = OroFonts.mono,
                fontSize = 10.sp,
                color = colors.faint,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun PrivacyPlaceholder() {
    val colors = LocalOroColors.current
    Column {
        Text(
            text = buildAnnotatedString {
                append(stringResource(R.string.placeholder_lead))
                withStyle(
                    SpanStyle(
                        textDecoration = TextDecoration.Underline,
                        color = colors.dim,
                    ),
                ) { append(stringResource(R.string.placeholder_never)) }
                append(stringResource(R.string.placeholder_tail))
            },
            fontFamily = OroFonts.serif,
            fontSize = 22.sp,
            lineHeight = 33.sp,
            color = colors.dim,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.placeholder_meta),
            fontFamily = OroFonts.mono,
            fontSize = 9.5.sp,
            letterSpacing = 0.24.em,
            color = colors.faint,
        )
    }
}

@Composable
private fun LiveTranscript(transcript: String, reducedMotion: Boolean) {
    val colors = LocalOroColors.current
    val scroll = rememberScrollState()

    // Progressive segment animation: the newest chunk fades in and rises 7dp
    // (approximated via baseline shift so the layout never jumps).
    var stable by remember { mutableStateOf("") }
    var rising by remember { mutableStateOf("") }
    val rise = remember { Animatable(1f) }
    LaunchedEffect(transcript) {
        if (!transcript.startsWith(stable + rising)) {
            stable = ""
            rising = ""
        }
        if (transcript != stable + rising) {
            stable = stable + rising
            rising = transcript.removePrefix(stable)
            if (reducedMotion) {
                rise.snapTo(1f)
            } else {
                rise.snapTo(0f)
                rise.animateTo(1f, tween(SEGMENT_RISE_MS, easing = OroEasing.segment))
            }
        }
        scroll.animateScrollTo(scroll.maxValue)
    }

    val caretAlpha = if (reducedMotion) 0.85f else blinkAlpha()

    Text(
        text = buildAnnotatedString {
            append(stable)
            withStyle(
                SpanStyle(
                    color = colors.tx.copy(alpha = rise.value),
                    baselineShift = BaselineShift(-0.22f * (1f - rise.value)),
                ),
            ) { append(rising) }
            append(" ")
            appendInlineContent(CARET_ID, "|")
        },
        inlineContent = mapOf(
            CARET_ID to androidx.compose.foundation.text.InlineTextContent(
                Placeholder(3.sp * 1.6f, 20.sp, PlaceholderVerticalAlign.TextCenter),
            ) {
                Box(
                    Modifier
                        .size(3.dp, 20.dp)
                        .background(colors.goldLine.copy(alpha = caretAlpha)),
                )
            },
        ),
        fontFamily = OroFonts.serif,
        fontSize = 20.sp,
        lineHeight = 32.4.sp,
        color = colors.tx,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll),
    )
}

@Composable
private fun blinkAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "caret")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            tween(550, easing = LinearEasing),
            RepeatMode.Reverse,
        ),
        label = "caretAlpha",
    )
    return alpha
}

@Composable
private fun EditableTranscript(transcript: String, onEdit: (String) -> Unit) {
    val colors = LocalOroColors.current
    BasicTextField(
        value = transcript,
        onValueChange = onEdit,
        textStyle = TextStyle(
            fontFamily = OroFonts.serif,
            fontSize = 20.sp,
            lineHeight = 32.4.sp,
            color = colors.tx,
        ),
        cursorBrush = SolidColor(colors.goldLine),
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxSize()
            .padding(bottom = 16.dp),
    )
}
