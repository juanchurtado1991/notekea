package app.notekea.feature.editor.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.properties.CustomProperty

sealed interface PropertyIntent : EditorIntent {
    data class OnFormEdit(val visit: Int, val edit: PropertyIntent) : PropertyIntent

    data class OnValueChange(val key: String, val value: PropertyValue) : PropertyIntent

    data class OnAddCustom(val property: CustomProperty) : PropertyIntent

    data object OnCustomSettings : PropertyIntent

    data class OnAddKnown(val property: KnownProperty) : PropertyIntent

    data class OnStatusAdd(val key: String, val status: String) : PropertyIntent

    data class OnRemove(val key: String) : PropertyIntent

    data class OnRename(val from: String, val to: String) : PropertyIntent

    /** Ignored once another note is open. */
    data class OnSourceEdit(val path: RelativePath, val yaml: String) : PropertyIntent

    data object OnSourceToggle : PropertyIntent
}
