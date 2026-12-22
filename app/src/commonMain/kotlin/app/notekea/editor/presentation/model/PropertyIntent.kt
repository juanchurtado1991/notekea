package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.preferences.domain.CustomProperty

/** What the user did in the properties above the note. */
sealed interface PropertyIntent : EditorIntent {
    /** [edit] was made in the form shown in [visit]; ignored once another note is open. */
    data class OnFormEdit(
        val visit: Int,
        val edit: PropertyIntent
    ) : PropertyIntent

    /** A property's value was edited. */
    data class OnValueChange(
        val key: String,
        val value: PropertyValue
    ) : PropertyIntent

    /** "Add property": a custom one from Settings, with its type's empty value; nothing if it is already there. */
    data class OnAddCustom(val property: CustomProperty) : PropertyIntent

    /** "Add property" → "Custom property…": Settings → Properties opens. */
    data object OnCustomSettings : PropertyIntent

    /** "Add property": one Notekea knows, with its starting value; nothing if it is already there. */
    data class OnAddKnown(val property: KnownProperty) : PropertyIntent

    /** "Add status…": [status] joins the user's statuses and becomes [key]'s value. */
    data class OnStatusAdd(
        val key: String,
        val status: String
    ) : PropertyIntent

    data class OnRemove(val key: String) : PropertyIntent

    data class OnRename(
        val from: String,
        val to: String
    ) : PropertyIntent

    /**
     * The YAML of [path]'s source view was typed: it replaces the frontmatter once typing pauses, or with any earlier
     * save. Ignored once another note is open.
     */
    data class OnSourceEdit(
        val path: RelativePath,
        val yaml: String
    ) : PropertyIntent

    /** "Show source" / "Show properties". */
    data object OnSourceToggle : PropertyIntent
}
