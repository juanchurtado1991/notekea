package app.notekea.tree.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.presentation.notesErrorMessage
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.resources.Res
import app.notekea.resources.tree_cancel
import app.notekea.resources.tree_today_unclear_create
import app.notekea.resources.tree_today_unclear_title
import org.jetbrains.compose.resources.stringResource

/** Asks before today's note is made beside those that may already be it, naming them. */
@Composable
internal fun UnclearTodayDialog(
    unclear: NotesError.DayUnclear,
    platformConventions: PlatformConventions,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    NotekeaConfirmDialog(
        stringResource(Res.string.tree_today_unclear_title),
        notesErrorMessage(unclear, platformConventions),
        stringResource(Res.string.tree_today_unclear_create),
        stringResource(Res.string.tree_cancel),
        onConfirm,
        onDismiss,
        isCancelDefault = true
    )
}

@Preview
@Composable
private fun UnclearTodayDialogPreview() {
    NotekeaPreviewThemes {
        UnclearTodayDialog(
            NotesError.DayUnclear(CalendarDate(2026, 12, 28), listOf(RelativePath("Diary/28 كانون الأول 2026.md"))),
            PreviewPlatformConventions.linux,
            {},
            {}
        )
    }
}
