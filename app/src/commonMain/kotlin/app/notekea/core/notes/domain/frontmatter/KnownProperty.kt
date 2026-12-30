package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.common.time.CalendarDate

enum class KnownProperty(val key: String) {
    CREATED("created"),
    TAGS("tags"),
    DUE("due"),
    STATUS("status");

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
