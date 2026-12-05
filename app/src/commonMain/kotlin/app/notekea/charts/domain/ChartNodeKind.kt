package app.notekea.charts.domain

/** What a JSON Canvas node is: text Notekea edits, or a file, a link or a group kept as Obsidian wrote it. */
enum class ChartNodeKind(val written: String) {
    TEXT(written = "text"),
    FILE(written = "file"),
    LINK(written = "link"),
    GROUP(written = "group");

    companion object {
        fun of(written: String?): ChartNodeKind = entries.firstOrNull { kind ->
            kind.written == written
        } ?: TEXT
    }
}
