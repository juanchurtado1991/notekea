package app.notekea.settings.presentation.properties

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSwitch
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.settings_properties_off
import org.jetbrains.compose.resources.stringResource

private const val CARD_MIN_HEIGHT_DP = 96
private const val ON_BORDER_ALPHA = 0.5f

/**
 * A property in Settings → Properties (design E, 2026-12-14): its icon, [name] and [kind], the switch that puts it
 * in new notes, its border lit while on, and under them the [start] value new notes get, or "Not in new notes".
 * [onRemove], for a property the person made, adds a × beside the switch.
 */
@Composable
internal fun PropertyCard(
    icon: ImageVector,
    name: String,
    kind: String,
    isOn: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: Pair<String, () -> Unit>? = null,
    start: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    val borderColor = if (isOn) {
        colors.primary.copy(alpha = ON_BORDER_ALPHA)
    } else {
        colors.outlineVariant
    }

    Surface(
        modifier = modifier.heightIn(min = CARD_MIN_HEIGHT_DP.dp),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer,
        border = BorderStroke(width = NotekeaDimensions.BorderWidth, color = borderColor)
    ) {
        Column(
            modifier = Modifier.padding(all = NotekeaDimensions.SpacingM),
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(size = NotekeaDimensions.IconSize),
                    tint = colors.onSurfaceVariant
                )

                Column(modifier = Modifier.weight(weight = 1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = kind,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                onRemove?.let { (label, remove) ->
                    NotekeaIconButton(icon = NotekeaIcons.Close, label = label, onClick = remove)
                }

                NotekeaSwitch(
                    isOn = isOn,
                    onToggle = { onToggle() },
                    label = name
                )
            }

            if (isOn) {
                start()
            } else {
                Text(
                    text = stringResource(resource = Res.string.settings_properties_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Preview
@Composable
private fun PropertyCardPreview() {
    NotekeaPreviewThemes {
        PropertyCard(
            icon = NotekeaIcons.PropertyText,
            name = "assignee",
            kind = "Text",
            isOn = true,
            onToggle = {},
            onRemove = "Remove assignee" to {}
        ) { Text(text = "Juan") }
    }
}
