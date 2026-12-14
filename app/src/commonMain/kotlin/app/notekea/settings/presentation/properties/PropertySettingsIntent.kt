package app.notekea.settings.presentation.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty

/** Settings → Properties: a property new notes start with turned on or off, or a status added or removed. */
sealed interface PropertySettingsIntent {
    data class OnNewNoteToggle(val property: KnownProperty) : PropertySettingsIntent

    data class OnStatusAdd(val status: String) : PropertySettingsIntent

    data class OnStatusRemove(val status: String) : PropertySettingsIntent
}
