package app.notekea.feature.graph.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.text.MarkdownLineStripper
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.graph.domain.GraphEdge
import app.notekea.feature.graph.domain.GraphNode
import app.notekea.feature.graph.presentation.model.GraphPreview

internal class GraphPreviews(
    private val vaultPath: String,
    private val noteTextCache: NoteTextCache,
    private val markdownLineStripper: MarkdownLineStripper
) {
    suspend fun of(
        entry: NoteEntry,
        lines: List<GraphEdge>,
        suggested: List<RelativePath>
    ): GraphPreview {
        val path = entry.file.path

        val body = noteTextCache.bodyOf(vaultPath, entry).orEmpty()

        return GraphPreview(
            path,
            path.nameWithoutExtension,
            GraphNode(path, 0).folder,
            snippetOf(body),
            connectedTo(path, lines),
            suggested
        )
    }

    private fun snippetOf(body: String): String = body
        .lineSequence()
        .filter {
            it.isNotBlank() && !LineMarks.of(it).isHeadingOrTag
        }.take(n = SNIPPET_LINES)
        .joinToString(separator = " ") {
            markdownLineStripper.strip(it, emptyList()).text
        }.take(MAX_SNIPPET)

    private companion object {
        const val MAX_SNIPPET = 220
        const val SNIPPET_LINES = 4
    }
}
