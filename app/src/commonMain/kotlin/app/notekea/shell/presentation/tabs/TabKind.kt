package app.notekea.shell.presentation.tabs

/**
 * What a tab shows: a note in the editor, another file's preview, a folder's grid, a tool of the vault, a chart in
 * its editor, or a path that no longer exists.
 */
enum class TabKind {
    NOTE,
    FILE,
    FOLDER,
    GRAPH,
    QUERY,
    TASKS,
    STUDY,
    CHARTS,
    CHART,
    SUGGESTIONS,
    MISSING
}
