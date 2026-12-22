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
 * "+ New property" under the cards; a click opens a short form in plain words: what it is
 * called, what it holds (words, a number or a date, with an example) and Create, which a name a known or custom
 * property already has keeps off.
 */
@Composable
internal fun NewPropertyCard(
    preferences: PropertyPreferences,
    onIntent: (PropertySettingsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    var isOpen by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier.fillMaxWidth(),
        MaterialTheme.shapes.medium,
        colors.surface,
        border = BorderStroke(NotekeaDimensions.BorderWidth, colors.outlineVariant)
    ) {
        if (isOpen) {
            NewPropertyForm(
                preferences,
                onIntent,
                { isOpen = false }
            )
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = NotekeaDimensions.ControlHeight + NotekeaDimensions.SpacingM)
                    .clickable(role = Role.Button) { isOpen = true }
                    .pointerHoverIcon(PointerIcon.Hand),
                Alignment.Center
            ) {
                Text(
                    stringResource(Res.string.settings_properties_new_open),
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
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(PropertyType.TEXT) }

    val canCreate = CustomNames.isFree(
        name.trim(),
        preferences
    )

    val colors = MaterialTheme.colorScheme

    val create = {
        if (canCreate) {
            onIntent(PropertySettingsIntent.OnCustomAdd(name, type))
            onClose()
        }
    }

    Column(
        Modifier.padding(NotekeaDimensions.SpacingM),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        Text(
            stringResource(Res.string.settings_properties_new),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface
        )

        NotekeaTextField(
            name,
            { name = it },
            Modifier.fillMaxWidth(),
            stringResource(Res.string.settings_properties_custom_name),
            onSubmit = create
        )

        Text(
            stringResource(Res.string.settings_properties_new_holds),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        NotekeaSegmentedControl(
            PropertyType.entries.map {
                NotekeaSegment(
                    stringResource(holdsOf(it)),
                    PropertyLabels.iconOf(it)
                )
            },
            type.ordinal,
            { type = PropertyType.entries[it] }
        )

        Text(
            stringResource(exampleOf(type)),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        Row(
            Modifier.align(Alignment.End),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            NotekeaButton(
                stringResource(Res.string.settings_properties_new_cancel),
                onClose,
                style = NotekeaButtonStyle.SECONDARY
            )

            NotekeaButton(
                stringResource(Res.string.settings_properties_new_create),
                create,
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
    NotekeaPreviewThemes { NewPropertyCard(PropertyPreferences(), {}) }
}
