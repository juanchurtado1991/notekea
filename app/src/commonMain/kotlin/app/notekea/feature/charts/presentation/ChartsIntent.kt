package app.notekea.feature.charts.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.charts.domain.ChartEdit
import kotlinx.coroutines.CompletableDeferred

sealed interface ChartsIntent {
    data class OnFindChange(val text: String) : ChartsIntent

    data class OnFilesChange(val attachments: Collection<RelativePath>) : ChartsIntent

    data class OnNotesChange(val notes: Collection<NoteEntry>) : ChartsIntent

    data class OnShownChange(val isListShown: Boolean, val open: Set<RelativePath>) : ChartsIntent

    data object OnCreate : ChartsIntent

    data class OnCreateNamed(val name: String) : ChartsIntent

    data object OnNameDismiss : ChartsIntent

    data class OnRenameRequest(val path: RelativePath) : ChartsIntent

    data class OnRenameNamed(val name: String) : ChartsIntent

    data object OnRenameDismiss : ChartsIntent

    data class OnDuplicate(val path: RelativePath, val suffix: String) : ChartsIntent

    data class OnReveal(val path: RelativePath) : ChartsIntent

    data class OnDeleteRequest(val path: RelativePath) : ChartsIntent

    data object OnDeleteConfirm : ChartsIntent

    data object OnDeleteDismiss : ChartsIntent

    data class OnOpen(val path: RelativePath) : ChartsIntent

    data class OnMoved(val from: RelativePath, val to: RelativePath) : ChartsIntent

    data class OnEmbedShown(val path: RelativePath, val isShown: Boolean) : ChartsIntent

    data class OnFlushRequest(val done: CompletableDeferred<Boolean>) : ChartsIntent

    data class OnUndo(val path: RelativePath) : ChartsIntent

    data class OnRedo(val path: RelativePath) : ChartsIntent

    data class OnDragEnd(val path: RelativePath) : ChartsIntent

    data class OnEdit(val path: RelativePath, val edit: ChartEdit) : ChartsIntent
}
