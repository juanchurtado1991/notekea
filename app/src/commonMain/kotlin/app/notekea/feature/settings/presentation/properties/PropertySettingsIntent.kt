package app.notekea.feature.settings.presentation.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import kotlinx.coroutines.CompletableDeferred

sealed interface PropertySettingsIntent {
    data class OnNewNoteToggle(val property: KnownProperty) : PropertySettingsIntent

    data class OnTagsChange(val text: String) : PropertySettingsIntent

    data class OnStatusAdd(val status: String) : PropertySettingsIntent

    data class OnStatusRemove(val status: String) : PropertySettingsIntent

    data class OnStatusDefault(val status: String) : PropertySettingsIntent

    data class OnCustomAdd(val name: String, val type: PropertyType) : PropertySettingsIntent

    data class OnCustomRemove(val name: String) : PropertySettingsIntent

    data class OnCustomToggle(val name: String) : PropertySettingsIntent

    data class OnCustomStart(val name: String, val text: String) : PropertySettingsIntent

    class OnFlushRequest(val done: CompletableDeferred<Unit>) : PropertySettingsIntent
}
