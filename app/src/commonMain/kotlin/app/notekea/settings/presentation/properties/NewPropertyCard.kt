package app.notekea.settings.presentation.properties

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.presentation.PropertyLabels
import app.notekea.core.preferences.domain.CustomNames
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegment
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSegmentedControl
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.settings_properties_custom_name
import app.notekea.resources.settings_properties_new
import app.notekea.resources.settings_properties_new_cancel
import app.notekea.resources.settings_properties_new_create
import app.notekea.resources.settings_properties_new_holds
import app.notekea.resources.settings_properties_new_open
import app.notekea.resources.settings_properties_type_date
import app.notekea.resources.settings_properties_type_date_hint
import app.notekea.resources.settings_properties_type_number
import app.notekea.resources.settings_properties_type_number_hint
import app.notekea.resources.settings_properties_type_text
import app.notekea.resources.settings_properties_type_text_hint
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * "+ New property" under the cards (design E, 2026-12-14); a click opens a short form in plain words: what it is
 * called, what it holds (words, a number or a date, with an example) and Create, which a name a known or custom
 * property already has keeps off.
 */
@Composable
internal fun NewPropertyCard(
    preferences: PropertyPreferences,
    onIntent: (PropertySettingsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    var isOpen by remember { mutableStateOf(value = false) }
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer,
        border = BorderStroke(width = NotekeaDimensions.BorderWidth, color = colors.outlineVariant)
    ) {
        if (isOpen) {
            NewPropertyForm(
                preferences = preferences,
                onIntent = onIntent,
                onClose = { isOpen = false }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NotekeaDimensions.ControlHeight + NotekeaDimensions.SpacingM)
                    .clickable(role = Role.Button) { isOpen = true }
                    .pointerHoverIcon(icon = PointerIcon.Hand),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(resource = Res.string.settings_properties_new_open),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary
                )
            }
        }
    }
}

@Composable
private fun NewPropertyForm(
    preferences: PropertyPreferences,
    onIntent: (PropertySettingsIntent) -> Unit,
    onClose: () -> Unit
) {
    var name by remember { mutableStateOf(value = "") }
    var type by remember { mutableStateOf(value = PropertyType.TEXT) }

    val canCreate = CustomNames.isFree(
        name = name.trim(),
        preferences = preferences
    )

    val colors = MaterialTheme.colorScheme

    val create = {
        if (canCreate) {
            onIntent(PropertySettingsIntent.OnCustomAdd(name = name, type = type))
            onClose()
        }
    }

    Column(
        modifier = Modifier.padding(all = NotekeaDimensions.SpacingM),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        Text(
            text = stringResource(resource = Res.string.settings_properties_new),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface
        )

        NotekeaTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(resource = Res.string.settings_properties_custom_name),
            onSubmit = create
        )

        Text(
            text = stringResource(resource = Res.string.settings_properties_new_holds),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        NotekeaSegmentedControl(
            segments = PropertyType.entries.map {
                NotekeaSegment(
                    label = stringResource(resource = holdsOf(type = it)),
                    icon = PropertyLabels.iconOf(type = it)
                )
            },
            selectedIndex = type.ordinal,
            onSelect = { type = PropertyType.entries[it] }
        )

        Text(
            text = stringResource(resource = exampleOf(type = type)),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        Row(
            modifier = Modifier.align(alignment = Alignment.End),
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
        ) {
            NotekeaButton(
                text = stringResource(resource = Res.string.settings_properties_new_cancel),
                onClick = onClose,
                style = NotekeaButtonStyle.SECONDARY
            )

            NotekeaButton(
                text = stringResource(resource = Res.string.settings_properties_new_create),
                onClick = create,
                enabled = canCreate
            )
        }
    }
}

private fun holdsOf(type: PropertyType): StringResource = when (type) {
    PropertyType.TEXT -> Res.string.settings_properties_type_text
    PropertyType.NUMBER -> Res.string.settings_properties_type_number
    PropertyType.DATE -> Res.string.settings_properties_type_date
}

private fun exampleOf(type: PropertyType): StringResource = when (type) {
    PropertyType.TEXT -> Res.string.settings_properties_type_text_hint
    PropertyType.NUMBER -> Res.string.settings_properties_type_number_hint
    PropertyType.DATE -> Res.string.settings_properties_type_date_hint
}

@Preview
@Composable
private fun NewPropertyCardPreview() {
    NotekeaPreviewThemes { NewPropertyCard(preferences = PropertyPreferences(), onIntent = {}) }
}
