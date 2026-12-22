package app.notekea.graph.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.graph.domain.GraphEdge

/**
 * [scope] and [depth] say what [dots] and [lines] hold around [center], kept while the notes lack it ([missingCenter]):
 * a rename may tell where it went. [selected] is the note the inspector shows as [preview]. [showsRelated] adds the
 * dashed edges, which need the index. [matchIndex] is -1 before any search move, and [reveals] counts the moves.
 */
data class GraphState(
    val isLoading: Boolean = true,
    val scope: GraphScope = GraphScope.THIS_NOTE,
    val depth: Int = 1,
    val center: RelativePath? = null,
    val missingCenter: RelativePath? = null,
    val dots: List<GraphDot> = emptyList(),
    val lines: List<GraphEdge> = emptyList(),
    val selected: RelativePath? = null,
    val preview: GraphPreview? = null,
    val folders: List<String> = emptyList(),
    val excludedFolders: Set<String> = emptySet(),
    val showsRelated: Boolean = true,
    val showsOrphans: Boolean = false,
    val isIndexReady: Boolean = true,
    val isTooLarge: Boolean = false,
    val isSearching: Boolean = false,
    val query: String = "",
    val matches: List<RelativePath> = emptyList(),
    val matchIndex: Int = -1,
    val reveals: Int = 0,
    val linked: RelativePath? = null,
    val linkFailed: Boolean = false,
    val isInspectorOpen: Boolean = true
) {
    val hasNoNote: Boolean
        get() = scope == GraphScope.THIS_NOTE && (center == null || center == missingCenter)

    val isWaitingForIndex: Boolean
        get() =
            !isIndexReady &&
                scope == GraphScope.THIS_NOTE &&
                showsRelated

    /** No note to go around: the tab asks to find one. */
    val needsNote: Boolean
        get() = !isLoading && hasNoNote

    /** A note with nothing around it, or a vault with no links: the tab teaches how to link. */
    val isEmpty: Boolean
        get() =
            !isLoading &&
                !needsNote &&
                lines.isEmpty() &&
                (dots.size <= 1 || !showsOrphans)
}
