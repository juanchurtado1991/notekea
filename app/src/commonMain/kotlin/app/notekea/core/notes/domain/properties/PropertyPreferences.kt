package app.notekea.core.notes.domain.properties

import app.notekea.core.notes.domain.frontmatter.KnownProperty

data class PropertyPreferences(
    val newNote: Set<KnownProperty> = DEFAULT_NEW_NOTE,
    val tags: List<String> = emptyList(),
    val statuses: List<String> = DEFAULT_STATUSES,
    val custom: List<CustomProperty> = emptyList(),
    val defaultStatus: String? = null
) {
    val startStatus: String
        get() = defaultStatus?.takeIf {
            it in statuses
        } ?: statuses.firstOrNull().orEmpty()

    val chosen: List<KnownProperty>
        get() = KnownProperty.entries.filter {
            it in newNote && (it != KnownProperty.TAGS || tags.isNotEmpty())
        }

    val customChosen: List<CustomProperty>
        get() = custom.filter { it.start != null }

    companion object {
        val DEFAULT_NEW_NOTE = setOf(KnownProperty.CREATED)
        val DEFAULT_STATUSES = listOf("TODO", "IN PROGRESS", "DONE")
    }
}
