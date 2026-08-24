package app.oro.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.oro.R
import app.oro.ui.OroIcons
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroFonts

/** Topbar: ORO wordmark left, "100% local" badge + settings gear right. */
@Composable
fun TopBar(
    settingsEnabled: Boolean,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalOroColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "ORO",
            fontFamily = OroFonts.mono,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            letterSpacing = 0.32.em,
            color = colors.goldTx,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .border(1.dp, colors.hair, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(colors.goldLine, CircleShape),
                )
                Text(
                    text = stringResource(R.string.badge_local),
                    fontFamily = OroFonts.mono,
                    fontSize = 10.sp,
                    color = colors.dim,
                )
            }
            Icon(
                imageVector = OroIcons.Tune,
                contentDescription = stringResource(R.string.settings_title),
                tint = if (settingsEnabled) colors.dim else colors.faint,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = settingsEnabled,
                        onClick = onSettings,
                    ),
            )
        }
    }
}
