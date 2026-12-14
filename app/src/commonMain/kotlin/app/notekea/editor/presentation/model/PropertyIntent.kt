package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.preferences.domain.CustomProperty

/** What the user did in the properties above the note. */
sealed interface PropertyIntent : EditorIntent {
    /** A property's value was edited (a field left, a box checked, a date picked, a list item added or removed). */
    data class OnValueChange(
        val key: String,
        val value: PropertyValue
    ) : PropertyIntent

    /** "Add property": a custom one made in Settings, under its name with its type's empty value; none if there. */
    data class OnAddCustom(val property: CustomProperty) : PropertyIntent

    /** "Add property" → "Custom property…": Settings → Properties opens, to make one. */
    data object OnCustomSettings : PropertyIntent

    /** "Add property": one Notekea knows, under its own name with the value it starts with; none if already there. */
    data class OnAddKnown(val property: KnownProperty) : PropertyIntent

    /** "Add status…" in a status's menu: [status] joins the person's statuses and becomes [key]'s value. */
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
     * The YAML of [path]'s source view, the lines between the `---`, was typed: it replaces the frontmatter as written
     * once typing pauses, like the note's text. Ignored once another note is open.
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

    /** The Properties header: folds or opens the form, remembered for every note. */
    data object OnFoldToggle : PropertyIntent

    /** "Show source" / "Show properties". */
    data object OnSourceToggle : PropertyIntent
}
