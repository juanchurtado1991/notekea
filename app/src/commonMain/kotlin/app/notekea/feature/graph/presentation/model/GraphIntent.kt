package app.notekea.feature.graph.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.ui.mvi.FeedIntent

sealed interface GraphIntent {
    data class OnNotesChange(val notes: Collection<NoteEntry>) :
        GraphIntent,
        FeedIntent

    data class OnIndexChange(val isReady: Boolean) :
        GraphIntent,
        FeedIntent

    data class OnRenamed(val from: RelativePath, val to: RelativePath) :
        GraphIntent,
        FeedIntent

    data class OnShownChange(val isShown: Boolean) :
        GraphIntent,
        FeedIntent

    data class OnOpen(val note: RelativePath?) : GraphIntent

    data class OnScopeSelect(val scope: GraphScope) : GraphIntent

    data class OnDepthSelect(val depth: Int) : GraphIntent

    data class OnNoteSelect(val path: RelativePath) : GraphIntent

    data class OnMove(val direction: GraphDirection) : GraphIntent

    data object OnOpenSelected : GraphIntent

    data class OnNoteOpen(val path: RelativePath) : GraphIntent

    data object OnBack : GraphIntent

    data object OnInspectorToggle : GraphIntent

    data object OnRelatedToggle : GraphIntent

    data object OnOrphansToggle : GraphIntent

    data object OnSearchOpen : GraphIntent

    data object OnSearchClose : GraphIntent

    data class OnQueryChange(val query: String) : GraphIntent

    data class OnMatchStep(val isForward: Boolean) : GraphIntent

    data class OnLink(val path: RelativePath) : GraphIntent

    data object OnLinkUndo : GraphIntent

    data class OnFolderToggle(val folder: String) : GraphIntent
}
