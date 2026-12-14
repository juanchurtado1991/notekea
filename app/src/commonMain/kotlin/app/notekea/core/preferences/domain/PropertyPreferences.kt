package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.frontmatter.KnownProperty

/**
 * The person's choices about properties, the same in every vault: those every new note starts with ([newNote]),
 * made by hand or by the chat, its default [tags] (the note gets `tags` only when there are some: the developer,
 * 2026-12-14), and the [statuses] the status property offers, in their order.
 */
data class PropertyPreferences(
    val newNote: Set<KnownProperty> = DEFAULT_NEW_NOTE,
    val tags: List<String> = emptyList(),
    val statuses: List<String> = DEFAULT_STATUSES
) {
    /** The properties a new note starts with, in their order: tags only when there are default ones. */
    val chosen: List<KnownProperty>
        get() = KnownProperty.entries.filter {
            if (it == KnownProperty.TAGS) tags.isNotEmpty() else it in newNote
        }

    companion object {
        /** The properties a switch turns on for new notes: tags come from the default tags instead. */
        val SWITCHED = KnownProperty.entries - KnownProperty.TAGS

        val DEFAULT_NEW_NOTE = setOf(KnownProperty.CREATED)
        val DEFAULT_STATUSES = listOf("TODO", "IN PROGRESS", "DONE")
    }
}
