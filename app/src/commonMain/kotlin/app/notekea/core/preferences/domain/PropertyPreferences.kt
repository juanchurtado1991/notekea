package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.frontmatter.KnownProperty

/**
 * The same in every vault: [newNote] properties new notes start with, default [tags] (written only when the switch is
 * on and there are some), and the [statuses] offered, in order.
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
    val startStatus: String
        get() = defaultStatus?.takeIf {
            it in statuses
        } ?: statuses.firstOrNull().orEmpty()

    /** In order; tags only when there are default ones. */
    val chosen: List<KnownProperty>
        get() = KnownProperty.entries.filter {
            it in newNote && (it != KnownProperty.TAGS || tags.isNotEmpty())
        }

    /** In order. */
    val customChosen: List<CustomProperty>
        get() = custom.filter { it.start != null }

    companion object {
        val DEFAULT_NEW_NOTE = setOf(KnownProperty.CREATED)
        val DEFAULT_STATUSES = listOf("TODO", "IN PROGRESS", "DONE")
    }
}
