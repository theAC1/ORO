package app.oro.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.oro.R
import app.oro.ui.OroIcons
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroEasing
import app.oro.ui.theme.OroFonts

/** Copy / Share / Clear — enabled only when transcript text exists. */
@Composable
fun ActionRow(
    hasText: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalOroColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ActionButton(OroIcons.Copy, stringResource(R.string.copy), colors.goldTx, hasText, onCopy)
        ActionButton(OroIcons.Share, stringResource(R.string.share), colors.goldTx, hasText, onShare)
        ActionButton(OroIcons.Clear, stringResource(R.string.clear), colors.dim, hasText, onClear)
    }
}

@Composable
private fun RowScope.ActionButton(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalOroColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.35f,
        animationSpec = tween(350),
        label = "actionAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(160, easing = OroEasing.press),
        label = "actionScale",
    )

    Row(
        modifier = Modifier
            .weight(1f)
            .height(46.dp)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            }
            .background(
                if (pressed) colors.sur else Color.Transparent,
                RoundedCornerShape(14.dp),
            )
            .border(1.dp, colors.hair, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            fontFamily = OroFonts.sans,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = colors.tx,
        )
    }
}
