package app.notekea.core.llm.domain

/** The chat model sizes by the [id] kept in settings, smallest first; an unknown kept id ("large") reads as none. */
enum class ModelSize(val id: String) {
    COMPACT("compact"),
    STANDARD("standard"),
    LARGE("26b"),
    LARGEST("31b");

    companion object {
        /** The size kept as [id], or null when nothing, or a size that no longer exists, was kept. */
        fun fromId(id: String?): ModelSize? = entries.firstOrNull { it.id == id }
    }
}
