package app.notekea.graph.presentation.model

import app.notekea.core.notes.domain.RelativePath

/**
 * What the inspector shows of the selected note: its plain-text [snippet], the notes it is [connected] to, and those
 * close in meaning but not linked, [suggested].
 */
data class GraphPreview(
    val path: RelativePath,
    val name: String,
    val folder: String,
    val snippet: String,
    val connected: List<RelativePath>,
    val suggested: List<RelativePath>
)
