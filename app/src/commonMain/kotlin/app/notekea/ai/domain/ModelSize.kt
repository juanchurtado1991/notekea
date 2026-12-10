package app.notekea.ai.domain

/** The three chat model sizes, by the [id] kept in the settings, smallest first. */
enum class ModelSize(val id: String) {
    COMPACT(id = "compact"),
    STANDARD(id = "standard"),
    LARGE(id = "large"),
    LARGEST(id = "largest");

    companion object {
        /** The size kept as [id], or null when nothing, or a size that no longer exists, was kept. */
        fun fromId(id: String?): ModelSize? = entries.firstOrNull { it.id == id }
    }
}
