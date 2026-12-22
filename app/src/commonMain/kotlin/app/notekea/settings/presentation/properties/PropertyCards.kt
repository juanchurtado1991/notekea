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
        PropertyLabels.iconOf(property),
        stringResource(PropertyLabels.labelOf(property)),
        stringResource(kindOf(property)),
        property in preferences.newNote,
        { onIntent(PropertySettingsIntent.OnNewNoteToggle(property)) },
        modifier
    ) {
        when (property) {
            KnownProperty.CREATED, KnownProperty.DUE -> CreationDay()

            KnownProperty.TAGS -> StartField(
                preferences.tags.joinToString(TAG_SEPARATOR),
                stringResource(Res.string.settings_properties_tags_none),
                { onIntent(PropertySettingsIntent.OnTagsChange(it)) }
            )

            KnownProperty.STATUS -> StartStatusPill(preferences, onIntent)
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
        PropertyLabels.iconOf(property.type),
        name,
        stringResource(
            resource = Res.string.settings_properties_yours,
            stringResource(PropertyLabels.labelOf(property.type))
        ),
        property.start != null,
        { onIntent(PropertySettingsIntent.OnCustomToggle(name)) },
        modifier,
        removeLabel to { onIntent(PropertySettingsIntent.OnCustomRemove(name)) }
    ) {
        if (property.type == PropertyType.DATE) {
            CreationDay()
        } else {
            StartField(
                property.start.orEmpty(),
                stringResource(Res.string.properties_empty),
                {
                    onIntent(PropertySettingsIntent.OnCustomStart(name, it))
                },
                {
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
        stringResource(Res.string.settings_properties_creation_day),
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
        value,
        onCommit,
        Modifier.fillMaxWidth(),
        placeholder,
        isValid = isValid
    )
}

private fun kindOf(property: KnownProperty): StringResource = when (property) {
    KnownProperty.CREATED, KnownProperty.DUE -> PropertyLabels.labelOf(PropertyType.DATE)
    KnownProperty.TAGS -> Res.string.settings_properties_kind_list
    KnownProperty.STATUS -> PropertyLabels.labelOf(KnownProperty.STATUS)
}

@Preview
@Composable
private fun KnownPropertyCardPreview() {
    NotekeaPreviewThemes {
        Column {
            KnownProperty.entries.forEach {
                KnownPropertyCard(it, PropertyPreferences(), {})
            }
        }
    }
}

@Preview
@Composable
private fun CustomPropertyCardPreview() {
    NotekeaPreviewThemes {
        CustomPropertyCard(
            CustomProperty("assignee", PropertyType.TEXT, "Juan"),
            {}
        )
    }
}
