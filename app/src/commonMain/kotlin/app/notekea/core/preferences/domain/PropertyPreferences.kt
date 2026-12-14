package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.frontmatter.KnownProperty

/**
 * The person's choices about properties, the same in every vault: those every new note starts with ([newNote]),
 * made by hand or by the chat, its default [tags] (the note gets `tags` only when the switch is on and there are
 * some) and the [statuses] the status property offers, in their order.
 */
data class PropertyPreferences(
    val newNote: Set<KnownProperty> = DEFAULT_NEW_NOTE,
    val tags: List<String> = emptyList(),
    val statuses: List<String> = DEFAULT_STATUSES,
    // The properties made in Settings, which "Add property" offers after the known ones.
    val custom: List<CustomProperty> = emptyList(),
    // The one a new status starts at ([startStatus]): the first when none is chosen or it was removed.
    val defaultStatus: String? = null
) {
    /** The status a new status property starts at. */
    val startStatus: String
        get() = defaultStatus?.takeIf {
            it in statuses
        } ?: statuses.firstOrNull().orEmpty()

    /** The properties a new note starts with, in their order: tags only when there are default ones. */
    val chosen: List<KnownProperty>
        get() = KnownProperty.entries.filter {
            it in newNote && (it != KnownProperty.TAGS || tags.isNotEmpty())
        }

    /** The custom properties a new note starts with, in their order. */
    val customChosen: List<CustomProperty>
        get() = custom.filter { it.start != null }

    companion object {
        val DEFAULT_NEW_NOTE = setOf(KnownProperty.CREATED)
        val DEFAULT_STATUSES = listOf("TODO", "IN PROGRESS", "DONE")
    }
}
