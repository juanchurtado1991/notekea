package app.notekea.chat.domain.context

/** Where the person is in Notekea: a note, another file, a folder, one of the views, or Settings. */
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
