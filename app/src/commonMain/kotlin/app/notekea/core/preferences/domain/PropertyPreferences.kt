package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.frontmatter.KnownProperty

/**
 * The person's choices about properties, the same in every vault: those every new note starts with ([newNote]),
 * made by hand or by the chat, and the [statuses] the status property offers, in their order.
 */
data class PropertyPreferences(
    val newNote: Set<KnownProperty> = DEFAULT_NEW_NOTE,
    val statuses: List<String> = DEFAULT_STATUSES
) {
    companion object {
        val DEFAULT_NEW_NOTE = setOf(KnownProperty.CREATED, KnownProperty.TAGS)
        val DEFAULT_STATUSES = listOf("TODO", "IN PROGRESS", "DONE")
    }
}
