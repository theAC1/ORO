package app.oro.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import app.oro.asr.Language
import app.oro.settings.OroSettings
import app.oro.settings.PauseSensitivity
import app.oro.settings.ThemeMode
import app.oro.ui.theme.LocalOroColors
import app.oro.ui.theme.OroFonts

/** The settings sheet (#5): everything local, nothing phones home. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: OroSettings,
    onDismiss: () -> Unit,
    onUpdate: (OroSettings) -> Unit,
) {
    val colors = LocalOroColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.sur2,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .background(colors.hair, RoundedCornerShape(2.dp)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 36.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                fontFamily = OroFonts.sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = colors.tx,
            )
            Spacer(Modifier.height(18.dp))

            SectionLabel(stringResource(R.string.section_appearance))
            ChoiceRow(
                options = ThemeMode.entries,
                selected = settings.themeMode,
                label = {
                    when (it) {
                        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                    }
                },
                onSelect = { onUpdate(settings.copy(themeMode = it)) },
            )
            Spacer(Modifier.height(18.dp))

            SectionLabel(stringResource(R.string.section_default_language))
            ChoiceRow(
                options = Language.entries,
                selected = settings.defaultLanguage,
                label = { it.label },
                onSelect = { onUpdate(settings.copy(defaultLanguage = it)) },
            )
            Spacer(Modifier.height(18.dp))

            SectionLabel(stringResource(R.string.section_pause))
            ChoiceRow(
                options = PauseSensitivity.entries,
                selected = settings.pauseSensitivity,
                label = {
                    when (it) {
                        PauseSensitivity.FAST -> stringResource(R.string.pause_fast)
                        PauseSensitivity.BALANCED -> stringResource(R.string.pause_balanced)
                        PauseSensitivity.PATIENT -> stringResource(R.string.pause_patient)
                    }
                },
                onSelect = { onUpdate(settings.copy(pauseSensitivity = it)) },
            )
            Spacer(Modifier.height(22.dp))

            ToggleRow(
                title = stringResource(R.string.setting_autocopy),
                caption = stringResource(R.string.setting_autocopy_caption),
                checked = settings.autoCopy,
                onChange = { onUpdate(settings.copy(autoCopy = it)) },
            )
            ToggleRow(
                title = stringResource(R.string.setting_filler),
                caption = stringResource(R.string.setting_filler_caption),
                checked = settings.fillerFilter,
                onChange = { onUpdate(settings.copy(fillerFilter = it)) },
            )
            ToggleRow(
                title = stringResource(R.string.setting_privacy),
                caption = stringResource(R.string.setting_privacy_caption),
                checked = settings.privacyScreen,
                onChange = { onUpdate(settings.copy(privacyScreen = it)) },
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = OroFonts.mono,
        fontSize = 9.5.sp,
        letterSpacing = 0.24.em,
        color = LocalOroColors.current.faint,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    val colors = LocalOroColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val active = option == selected
            Box(
                modifier = Modifier
                    .background(
                        if (active) colors.gold else colors.sur2,
                        RoundedCornerShape(10.dp),
                    )
                    .border(
                        1.dp,
                        if (active) colors.gold else colors.hair,
                        RoundedCornerShape(10.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelect(option) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = label(option),
                    fontFamily = OroFonts.mono,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                    color = if (active) colors.ink else colors.dim,
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    caption: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val colors = LocalOroColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = OroFonts.sans,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = colors.tx,
            )
            Text(
                text = caption,
                fontFamily = OroFonts.mono,
                fontSize = 9.5.sp,
                color = colors.faint,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.gold,
                checkedThumbColor = colors.ink,
                uncheckedTrackColor = colors.sur,
                uncheckedThumbColor = colors.dim,
                uncheckedBorderColor = colors.hair,
            ),
        )
    }
}
