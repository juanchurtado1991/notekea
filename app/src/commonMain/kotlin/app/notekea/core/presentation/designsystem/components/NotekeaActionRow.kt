package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val ROW_HEIGHT_DP = 36

/**
 * An action offered on an empty place, with its shortcut's [keys] as keycaps at the end, so the row also teaches it.
 */
@Composable
fun NotekeaActionRow(
    icon: ImageVector,
    label: String,
    keys: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.small

    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT_DP.dp)
            .focusBorder(color = MaterialTheme.colorScheme.primary, shape = shape)
            .clip(shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .padding(horizontal = NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            MaterialTheme.colorScheme.primary
        )

        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.weight(1f))
        NotekeaKeycaps(keys)
    }
}
