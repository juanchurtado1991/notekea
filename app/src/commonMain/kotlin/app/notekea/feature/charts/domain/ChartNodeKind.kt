package app.notekea.feature.charts.domain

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
