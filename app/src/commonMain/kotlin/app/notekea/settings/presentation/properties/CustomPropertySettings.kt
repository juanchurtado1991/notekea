package app.notekea.settings.presentation.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.presentation.PropertyLabels
import app.notekea.core.preferences.domain.CustomNames
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.settings_properties_custom
import app.notekea.resources.settings_properties_custom_add
import app.notekea.resources.settings_properties_custom_hint
import app.notekea.resources.settings_properties_custom_name
import app.notekea.resources.settings_properties_custom_remove
import app.notekea.resources.settings_properties_custom_type
import org.jetbrains.compose.resources.stringResource

/**
 * Custom properties (the developer, 2026-12-14): the ones made, each with its type, removed with its ×, then a new
 * one's name, type and Add; a name a known or custom property already has is not offered.
 */
@Composable
internal fun CustomPropertiesGroup(preferences: PropertyPreferences, onIntent: (PropertySettingsIntent) -> Unit) {
    NotekeaSettingsGroup(
        header = stringResource(resource = Res.string.settings_properties_custom),
        footnote = stringResource(resource = Res.string.settings_properties_custom_hint),
        rows = preferences.custom.map { property ->
            @Composable { CustomRow(property = property, onIntent = onIntent) }
        } + listOf(@Composable { NewCustomRow(preferences = preferences, onIntent = onIntent) })
    )
}

@Composable
private fun CustomRow(property: CustomProperty, onIntent: (PropertySettingsIntent) -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NotekeaDimensions.SpacingM, vertical = NotekeaDimensions.SpacingXs),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = PropertyLabels.iconOf(type = property.type),
            contentDescription = null,
            modifier = Modifier.size(size = NotekeaDimensions.IconSize),
            tint = colors.onSurfaceVariant
        )

        Text(
            text = property.name,
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface
        )

        Text(
            text = stringResource(resource = PropertyLabels.labelOf(type = property.type)),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        NotekeaIconButton(
            icon = NotekeaIcons.Close,
            label = stringResource(resource = Res.string.settings_properties_custom_remove, property.name),
            onClick = { onIntent(PropertySettingsIntent.OnCustomRemove(name = property.name)) }
        )
    }
}

/** A new custom property's name, its type and Add, which Enter does too; the name empties once it is added. */
@Composable
private fun NewCustomRow(preferences: PropertyPreferences, onIntent: (PropertySettingsIntent) -> Unit) {
    var name by remember { mutableStateOf(value = "") }
    var type by remember { mutableStateOf(value = PropertyType.TEXT) }
    val canAdd = CustomNames.isFree(name = name.trim(), preferences = preferences)

    val add = {
        if (canAdd) {
            onIntent(PropertySettingsIntent.OnCustomAdd(name = name, type = type))
            name = ""
        }
    }

    NotekeaSettingsRow(label = "") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotekeaTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = stringResource(resource = Res.string.settings_properties_custom_name),
                onSubmit = add
            )

            NotekeaPopUpButton(
                choice = stringResource(resource = PropertyLabels.labelOf(type = type)),
                choices = PropertyType.entries.map { each ->
                    NotekeaMenuItem(
                        label = stringResource(resource = PropertyLabels.labelOf(type = each)),
                        onClick = { type = each },
                        icon = PropertyLabels.iconOf(type = each),
                        isChecked = each == type
                    )
                },
                label = stringResource(resource = Res.string.settings_properties_custom_type)
            )

            NotekeaButton(
                text = stringResource(resource = Res.string.settings_properties_custom_add),
                onClick = add,
                style = NotekeaButtonStyle.SECONDARY,
                enabled = canAdd
            )
        }
    }
}

@Preview
@Composable
private fun CustomPropertiesGroupPreview() {
    NotekeaPreviewThemes {
        CustomPropertiesGroup(
            preferences = PropertyPreferences(
                custom = listOf(CustomProperty(name = "assignee", type = PropertyType.TEXT))
            ),
            onIntent = {}
        )
    }
}
