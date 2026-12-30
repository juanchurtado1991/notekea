package app.notekea.shell.presentation.follow

internal enum class ShownPanel {
    FILES,
    BOOKMARKS,
    OUTLINE,
    CHAT,
    GRAPH,
    TASKS,
    QUERY,
    RELATED,
    BACKLINKS;

    companion object {
        fun named(name: String?): ShownPanel? = entries.firstOrNull { it.name.equals(name, true) }
    }
}
