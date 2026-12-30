package app.notekea.feature.settings.presentation.properties

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.domain.frontmatter.YamlValues
import app.notekea.core.notes.domain.properties.CustomProperty
import app.notekea.core.notes.domain.properties.PropertyPreferences
import app.notekea.core.ui.notes.PropertyLabels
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
                        YamlValues.NUMBER.matches(it)
                }
            )
        }
    }
}

@Composable
private fun CreationDay() {
    NotekeaMutedText(stringResource(Res.string.settings_properties_creation_day))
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
