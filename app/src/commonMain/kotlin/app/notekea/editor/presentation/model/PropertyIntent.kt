package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.preferences.domain.CustomProperty

/** What the user did in the properties above the note. */
sealed interface PropertyIntent : EditorIntent {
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
     * The YAML of [path]'s source view was typed: it replaces the frontmatter once typing pauses. Ignored once another
     * note is open.
     */
    data class OnSourceEdit(
        val path: RelativePath,
        val yaml: String
    ) : PropertyIntent

    /** [path]'s source view was left: its YAML replaces the frontmatter at once. Ignored once another note is open. */
    data class OnSourceCommit(
        val path: RelativePath,
        val yaml: String
    ) : PropertyIntent

    /** "Show source" / "Show properties". */
    data object OnSourceToggle : PropertyIntent
}
