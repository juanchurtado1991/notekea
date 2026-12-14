package app.notekea.settings.presentation.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType

/**
 * Settings → Properties: a property new notes start with turned on or off, their default tags typed, a status or a
 * custom property added or removed.
 */
sealed interface PropertySettingsIntent {
    data class OnNewNoteToggle(val property: KnownProperty) : PropertySettingsIntent

    /** The default tags as typed: separated by commas or spaces, with or without `#`. */
    data class OnTagsChange(val text: String) : PropertySettingsIntent

    data class OnStatusAdd(val status: String) : PropertySettingsIntent

    data class OnStatusRemove(val status: String) : PropertySettingsIntent

    /** The status a new status property starts at. */
    data class OnStatusDefault(val status: String) : PropertySettingsIntent

    /** A custom property made: [name], of [type]; nothing when the name is not one a property can have, or taken. */
    data class OnCustomAdd(
        val name: String,
        val type: PropertyType
    ) : PropertySettingsIntent

    data class OnCustomRemove(val name: String) : PropertySettingsIntent
}
