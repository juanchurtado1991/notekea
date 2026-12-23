package app.notekea.charts.presentation

import app.notekea.charts.domain.ChartEdit
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CompletableDeferred

sealed interface ChartsIntent {
    /** The words typed in Find, above the charts. */
    data class OnFindChange(val text: String) : ChartsIntent

    /** The vault's files other than notes, as its tree has them: its charts are the `.canvas` files. */
    data class OnFilesChange(val attachments: Collection<RelativePath>) : ChartsIntent

    /** The vault's notes, as its tree has them: the list counts again the notes that show each chart. */
    data class OnNotesChange(val notes: Collection<NoteEntry>) : ChartsIntent

    /** Whether the Charts list shows, and the charts open in a tab: read only then. */
    data class OnShownChange(
        val isListShown: Boolean,
        val open: Set<RelativePath>
    ) : ChartsIntent

    /** New chart: its name is asked first. */
    data object OnCreate : ChartsIntent

    /** The name given to the new chart: an empty one made under it at the vault's root, opened in a tab. */
    data class OnCreateNamed(val name: String) : ChartsIntent

    /** The name was not given: no chart is made. */
    data object OnNameDismiss : ChartsIntent

    /** Rename… on a chart's card: its new name is asked. */
    data class OnRenameRequest(val path: RelativePath) : ChartsIntent

    /** The new name: the vault's tree renames the chart, and the links to it follow. */
    data class OnRenameNamed(val name: String) : ChartsIntent

    data object OnRenameDismiss : ChartsIntent

    /** Duplicate: a copy beside it, named with [suffix] (the localized "copy"). */
    data class OnDuplicate(
        val path: RelativePath,
        val suffix: String
    ) : ChartsIntent

    /** Show in files: the vault's tree shows the chart's file. */
    data class OnReveal(val path: RelativePath) : ChartsIntent

    /** Delete on a chart's card: asked first, saying the notes that show it. */
    data class OnDeleteRequest(val path: RelativePath) : ChartsIntent

    /** The chart asked about goes to the trash. */
    data object OnDeleteConfirm : ChartsIntent

    data object OnDeleteDismiss : ChartsIntent

    data class OnOpen(val path: RelativePath) : ChartsIntent

    /** An entry of the vault moved or was renamed: the charts shown at [from], or in that folder, are at [to]. */
    data class OnMoved(
        val from: RelativePath,
        val to: RelativePath
    ) : ChartsIntent

    /** A place in a note shows the chart at [path], or no longer does. */
    data class OnEmbedShown(
        val path: RelativePath,
        val isShown: Boolean
    ) : ChartsIntent

    /** The window or the vault is closing: [done] says whether every change waiting could be written. */
    data class OnFlushRequest(val done: CompletableDeferred<Boolean>) : ChartsIntent

    data class OnUndo(val path: RelativePath) : ChartsIntent

    data class OnRedo(val path: RelativePath) : ChartsIntent

    /** A drag in the chart at [path] ended: its moves were one step. */
    data class OnDragEnd(val path: RelativePath) : ChartsIntent

    /** A change made in the chart at [path]'s editor, saved a moment after. */
    data class OnEdit(
        val path: RelativePath,
        val edit: ChartEdit
    ) : ChartsIntent
}
