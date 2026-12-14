package app.notekea.settings.presentation.properties

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.presentation.PropertyLabels
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.properties_empty
import app.notekea.resources.settings_properties_creation_day
import app.notekea.resources.settings_properties_custom_remove
import app.notekea.resources.settings_properties_kind_list
import app.notekea.resources.settings_properties_tags_none
import app.notekea.resources.settings_properties_yours
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val TAG_SEPARATOR = ", "

/** A property Notekea knows: dates start on the day the note is made, tags as typed, the status at the start one. */
@Composable
internal fun KnownPropertyCard(
    property: KnownProperty,
    preferences: PropertyPreferences,
    onIntent: (PropertySettingsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    PropertyCard(
        icon = PropertyLabels.iconOf(property = property),
        name = stringResource(resource = PropertyLabels.labelOf(property = property)),
        kind = stringResource(resource = kindOf(property = property)),
        isOn = property in preferences.newNote,
        onToggle = { onIntent(PropertySettingsIntent.OnNewNoteToggle(property = property)) },
        modifier = modifier
    ) {
        when (property) {
            KnownProperty.CREATED, KnownProperty.DUE -> CreationDay()

            KnownProperty.TAGS -> StartField(
                value = preferences.tags.joinToString(separator = TAG_SEPARATOR),
                placeholder = stringResource(resource = Res.string.settings_properties_tags_none),
                onCommit = { onIntent(PropertySettingsIntent.OnTagsChange(text = it)) }
            )

            KnownProperty.STATUS -> StartStatusPill(preferences = preferences, onIntent = onIntent)
        }
    }
}

/** A property the person made: a text or number starts as typed, a date on the day the note is made. */
@Composable
internal fun CustomPropertyCard(
    property: CustomProperty,
    onIntent: (PropertySettingsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val name = property.name
    val removeLabel = stringResource(resource = Res.string.settings_properties_custom_remove, name)

    PropertyCard(
        icon = PropertyLabels.iconOf(type = property.type),
        name = name,
        kind = stringResource(
            resource = Res.string.settings_properties_yours,
            stringResource(resource = PropertyLabels.labelOf(type = property.type))
        ),
        isOn = property.start != null,
        onToggle = { onIntent(PropertySettingsIntent.OnCustomToggle(name = name)) },
        modifier = modifier,
        onRemove = removeLabel to { onIntent(PropertySettingsIntent.OnCustomRemove(name = name)) }
    ) {
        if (property.type == PropertyType.DATE) {
            CreationDay()
        } else {
            StartField(
                value = property.start.orEmpty(),
                placeholder = stringResource(resource = Res.string.properties_empty),
                onCommit = {
                    onIntent(PropertySettingsIntent.OnCustomStart(name = name, text = it))
                },
                isValid = {
                    property.type != PropertyType.NUMBER ||
                        it.isBlank() ||
                        it.toDoubleOrNull() != null
                }
            )
        }
    }
}

@Composable
private fun CreationDay() {
    Text(
        text = stringResource(resource = Res.string.settings_properties_creation_day),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun StartField(
    value: String,
    placeholder: String,
    onCommit: (String) -> Unit,
    isValid: (String) -> Boolean = { true }
) {
    NotekeaPropertyField(
        value = value,
        onCommit = onCommit,
        modifier = Modifier.fillMaxWidth(),
        placeholder = placeholder,
        isValid = isValid
    )
}

private fun kindOf(property: KnownProperty): StringResource = when (property) {
    KnownProperty.CREATED, KnownProperty.DUE -> PropertyLabels.labelOf(type = PropertyType.DATE)
    KnownProperty.TAGS -> Res.string.settings_properties_kind_list
    KnownProperty.STATUS -> PropertyLabels.labelOf(property = KnownProperty.STATUS)
}

@Preview
@Composable
private fun KnownPropertyCardPreview() {
    NotekeaPreviewThemes {
        Column {
            KnownProperty.entries.forEach {
                KnownPropertyCard(property = it, preferences = PropertyPreferences(), onIntent = {})
            }
        }
    }
}

@Preview
@Composable
private fun CustomPropertyCardPreview() {
    NotekeaPreviewThemes {
        CustomPropertyCard(
            property = CustomProperty(name = "assignee", type = PropertyType.TEXT, start = "Juan"),
            onIntent = {}
        )
    }
}
