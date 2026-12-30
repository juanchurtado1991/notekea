package app.notekea.feature.chat.domain.context

enum class WorkPlace(val said: String) {
    NOTE("the note"),
    FILE("the file"),
    FOLDER("the folder"),
    GRAPH("the graph view"),
    QUERY("the query view"),
    TASKS("the tasks view"),
    STUDY("the study cards"),
    CHARTS("the charts list"),
    CHART("the chart"),
    SUGGESTIONS("the suggestions"),
    SETTINGS("Settings")
}
