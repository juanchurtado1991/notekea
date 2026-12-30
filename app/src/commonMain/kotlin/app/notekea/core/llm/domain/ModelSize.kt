package app.notekea.core.llm.domain

enum class ModelSize(val id: String) {
    COMPACT("compact"),
    STANDARD("standard"),
    LARGE("26b"),
    LARGEST("31b");

    companion object {
        fun fromId(id: String?): ModelSize? = entries.firstOrNull { it.id == id }
    }
}
