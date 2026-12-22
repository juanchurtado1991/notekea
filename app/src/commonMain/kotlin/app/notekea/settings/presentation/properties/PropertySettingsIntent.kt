package app.notekea.settings.presentation.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import kotlinx.coroutines.CompletableDeferred

/** Settings → Properties: what new notes start with, the statuses, and custom properties. */
sealed interface PropertySettingsIntent {
    data class OnNewNoteToggle(val property: KnownProperty) : PropertySettingsIntent

    /** The default tags as typed: separated by commas or spaces, with or without `#`. */
    data class OnTagsChange(val text: String) : PropertySettingsIntent

    data class OnStatusAdd(val status: String) : PropertySettingsIntent

    data class OnStatusRemove(val status: String) : PropertySettingsIntent

    /** The status a new status property starts at. */
    data class OnStatusDefault(val status: String) : PropertySettingsIntent

    /** A custom property made: [name], of [type]; nothing when the name is invalid or taken. */
    data class OnCustomAdd(
        val name: String,
        val type: PropertyType
    ) : PropertySettingsIntent

    data class OnCustomRemove(val name: String) : PropertySettingsIntent

    /** A custom property turned on or off for new notes; on, it starts empty. */
    data class OnCustomToggle(val name: String) : PropertySettingsIntent

    /** The value a custom property starts at in new notes, as typed. */
    data class OnCustomStart(
        val name: String,
        val text: String
    ) : PropertySettingsIntent

    /** The window is about to close: [done] completes once what was changed is saved. */
    class OnFlushRequest(val done: CompletableDeferred<Unit>) : PropertySettingsIntent
}
