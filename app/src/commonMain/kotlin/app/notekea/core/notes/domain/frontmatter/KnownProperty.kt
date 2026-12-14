package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.CalendarDate

/**
 * The properties Notekea knows (the developer, 2026-12-14): offered first by "Add property", each with the [key] it
 * is written under, which Obsidian and the queries read, and the value it starts with. New notes start with those the
 * person chose in Settings → Properties.
 */
enum class KnownProperty(val key: String) {
    CREATED(key = "created"),
    TAGS(key = "tags"),
    DUE(key = "due"),
    STATUS(key = "status");

    /** The value it starts with: a date [today], the [tags] given, or the first of the person's [statuses]. */
    fun startValue(
        today: CalendarDate,
        statuses: List<String>,
        tags: List<String> = emptyList()
    ): PropertyValue = when (this) {
        CREATED, DUE -> PropertyValue.Date(date = today)
        TAGS -> PropertyValue.Items(items = tags)
        STATUS -> PropertyValue.Text(text = statuses.firstOrNull().orEmpty())
    }

    companion object {
        /** Whether [key] names the status, whose value is one of the person's statuses. */
        fun isStatus(key: String): Boolean = key.lowercase() == STATUS.key
    }
}
