package app.notekea.core.notes.presentation

import androidx.compose.runtime.Composable
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.platform.displayPath
import app.notekea.resources.Res
import app.notekea.resources.error_notes_changed_on_disk
import app.notekea.resources.error_notes_clipboard_image_unreadable
import app.notekea.resources.error_notes_clipboard_tool_missing
import app.notekea.resources.error_notes_day_unclear
import app.notekea.resources.error_notes_entry_missing
import app.notekea.resources.error_notes_hidden_name
import app.notekea.resources.error_notes_invalid_name
import app.notekea.resources.error_notes_name_taken
import app.notekea.resources.error_notes_open_failed
import app.notekea.resources.error_notes_operation_failed
import app.notekea.resources.error_notes_permission_denied
import app.notekea.resources.error_notes_reveal_failed
import app.notekea.resources.error_notes_unreadable
import app.notekea.resources.error_notes_vault_missing
import org.jetbrains.compose.resources.stringResource

/** Entries are named by their vault path (`Recipes/Arepas.md`); the vault folder as users read paths (`~/Notes`). */
@Composable
internal fun notesErrorMessage(
    error: NotesError,
    platformConventions: PlatformConventions
): String {
    val shownVault: (String) -> String = {
        displayPath(it, platformConventions)
    }

    return when (error) {
        is NotesError.ChangedOnDisk -> {
            stringResource(
                Res.string.error_notes_changed_on_disk,
                error.path
            )
        }

        is NotesError.DayUnclear -> {
            stringResource(
                Res.string.error_notes_day_unclear,
                error.notes.joinToString(", ") { it.bare() }
            )
        }

        is NotesError.EntryMissing -> {
            stringResource(
                Res.string.error_notes_entry_missing,
                error.path
            )
        }

        NotesError.HiddenName -> {
            stringResource(Res.string.error_notes_hidden_name)
        }

        NotesError.InvalidName -> {
            stringResource(Res.string.error_notes_invalid_name)
        }

        is NotesError.NameTaken -> {
            stringResource(Res.string.error_notes_name_taken, error.name)
        }

        is NotesError.OperationFailed -> {
            stringResource(
                Res.string.error_notes_operation_failed,
                error.path
            )
        }

        is NotesError.Unreadable -> {
            stringResource(Res.string.error_notes_unreadable, error.path)
        }

        is NotesError.PermissionDenied -> {
            stringResource(
                Res.string.error_notes_permission_denied,
                shownVault(error.path)
            )
        }

        is NotesError.RevealFailed -> {
            stringResource(
                Res.string.error_notes_reveal_failed,
                error.path
            )
        }

        is NotesError.OpenFailed -> {
            stringResource(Res.string.error_notes_open_failed, error.path)
        }

        NotesError.ClipboardImageUnreadable -> {
            stringResource(
                Res.string.error_notes_clipboard_image_unreadable
            )
        }

        is NotesError.ClipboardToolMissing -> {
            stringResource(
                Res.string.error_notes_clipboard_tool_missing,
                error.tool
            )
        }

        is NotesError.VaultMissing -> {
            stringResource(
                Res.string.error_notes_vault_missing,
                shownVault(error.path)
            )
        }
    }
}
