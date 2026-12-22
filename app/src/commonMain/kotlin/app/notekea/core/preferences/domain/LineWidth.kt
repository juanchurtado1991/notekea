package app.notekea.core.preferences.domain

/** A readable column, a wide page, or the whole pane. */
enum class LineWidth(val id: String) {
    READABLE("readable"),
    WIDE("wide"),
    FULL("full");

    companion object {
        fun fromId(id: String?): LineWidth = entries.firstOrNull { it.id == id } ?: WIDE
    }
}
