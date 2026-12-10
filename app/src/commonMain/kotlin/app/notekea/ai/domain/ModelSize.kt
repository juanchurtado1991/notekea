package app.notekea.ai.domain

/**
 * The chat model sizes, by the [id] kept in the settings, smallest first. The 26B and 31B have ids of their own:
 * "large" named the 12B before 2026-12-10, and a kept one is read as none.
 */
enum class ModelSize(val id: String) {
    COMPACT(id = "compact"),
    STANDARD(id = "standard"),
    LARGE(id = "26b"),
    LARGEST(id = "31b");

    companion object {
        /** The size kept as [id], or null when nothing, or a size that no longer exists, was kept. */
        fun fromId(id: String?): ModelSize? = entries.firstOrNull { it.id == id }
    }
}
