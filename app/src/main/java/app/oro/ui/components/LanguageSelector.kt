package app.oro.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.oro.asr.Language
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroEasing
import app.oro.ui.theme.OroFonts

private const val SLIDE_MS = 280

/** Segmented language control with the sliding gold pill indicator. */
@Composable
fun LanguageSelector(
    selected: Language,
    enabled: Boolean,
    onSelect: (Language) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalOroColors.current
    val languages = Language.entries
    val selectedIndex = languages.indexOf(selected)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(colors.sur, RoundedCornerShape(21.dp)),
    ) {
        val segmentWidth = maxWidth / languages.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = tween(SLIDE_MS, easing = OroEasing.slide),
            label = "langIndicator",
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .padding(3.dp)
                .background(colors.gold, RoundedCornerShape(18.dp)),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            languages.forEach { language ->
                val active = language == selected
                val labelColor by animateColorAsState(
                    targetValue = if (active) colors.ink else colors.dim,
                    animationSpec = tween(SLIDE_MS),
                    label = "langLabel",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = enabled && !active,
                        ) { onSelect(language) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = language.label,
                        fontFamily = OroFonts.mono,
                        fontSize = 12.sp,
                        letterSpacing = 0.1.em,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor,
                    )
                }
            }
        }
    }
}
