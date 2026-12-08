package space.bitos.app.ui.designsystem

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import space.bitos.app.ui.theme.BitOSColors

/**
 * BitOS design-system toggle switch: crisp white thumb on the brand-primary
 * track when checked, bordered surface-elevated track when unchecked. Avoids
 * Material 3's default dark thumb on light surfaces.
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = BitOSColors.primary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = BitOSColors.textSecondary,
            uncheckedTrackColor = BitOSColors.surfaceElevated,
            uncheckedBorderColor = BitOSColors.border,
            disabledCheckedThumbColor = Color.White.copy(alpha = 0.7f),
            disabledCheckedTrackColor = BitOSColors.primary.copy(alpha = 0.35f),
            disabledUncheckedThumbColor = BitOSColors.textTertiary,
            disabledUncheckedTrackColor = BitOSColors.surface,
            disabledUncheckedBorderColor = BitOSColors.border.copy(alpha = 0.4f),
        ),
    )
}
