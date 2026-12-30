package app.notekea.feature.graph.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.graph.domain.GraphEdge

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

    val needsNote: Boolean
        get() = !isLoading && hasNoNote

    val isEmpty: Boolean
        get() =
            !isLoading &&
                !needsNote &&
                lines.isEmpty() &&
                (dots.size <= 1 || !showsOrphans)

    val hidesFolders: Boolean
        get() = folders.any { it in excludedFolders }
}
