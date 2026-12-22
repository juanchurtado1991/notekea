package app.notekea.charts.domain

/** What a JSON Canvas node is: text Notekea edits, or a file, a link or a group kept as Obsidian wrote it. */
enum class ChartNodeKind(val written: String) {
    TEXT("text"),
    FILE("file"),
    LINK("link"),
    GROUP("group");

    companion object {
        fun of(written: String?): ChartNodeKind = entries.firstOrNull { kind ->
            kind.written == written
        } ?: TEXT
    }
}
