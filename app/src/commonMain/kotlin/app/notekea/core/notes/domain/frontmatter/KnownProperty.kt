package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.CalendarDate

/** Properties offered first by "Add property", each with the [key] Obsidian and queries read it under. */
enum class KnownProperty(val key: String) {
    CREATED("created"),
    TAGS("tags"),
    DUE("due"),
    STATUS("status");

    /** A date [today], the [tags] given, or the [status] new ones start at. */
    fun startValue(
        today: CalendarDate,
        status: String,
        tags: List<String> = emptyList()
    ): PropertyValue = when (this) {
        CREATED, DUE -> PropertyValue.Date(today)
        TAGS -> PropertyValue.Items(tags)
        STATUS -> PropertyValue.Text(status)
    }

    companion object {
        fun isStatus(key: String): Boolean = key.lowercase() == STATUS.key
    }
}
