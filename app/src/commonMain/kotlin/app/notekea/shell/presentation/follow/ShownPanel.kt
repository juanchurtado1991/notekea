package app.notekea.shell.presentation.follow

/** A panel a chat step may name; the files and the bookmarks are both in the sidebar. */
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
