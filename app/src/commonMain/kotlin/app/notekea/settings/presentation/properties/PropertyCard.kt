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
 * A property in Settings → Properties: its icon, [name] and [kind], the switch that puts it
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
        colors.primary.copy(ON_BORDER_ALPHA)
    } else {
        colors.outlineVariant
    }

    Surface(
        modifier.heightIn(CARD_MIN_HEIGHT_DP.dp),
        MaterialTheme.shapes.medium,
        colors.surface,
        border = BorderStroke(NotekeaDimensions.BorderWidth, borderColor)
    ) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingM),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    null,
                    Modifier.size(NotekeaDimensions.IconSize),
                    colors.onSurfaceVariant
                )

                Column(Modifier.weight(1f)) {
                    Text(
                        name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        kind,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                onRemove?.let { (label, remove) ->
                    NotekeaIconButton(NotekeaIcons.Close, label, remove)
                }

                NotekeaSwitch(
                    isOn,
                    { onToggle() },
                    name
                )
            }

            if (isOn) {
                start()
            } else {
                Text(
                    stringResource(Res.string.settings_properties_off),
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
            NotekeaIcons.PropertyText,
            "assignee",
            "Text",
            true,
            {},
            onRemove = "Remove assignee" to {}
        ) { Text("Juan") }
    }
}
