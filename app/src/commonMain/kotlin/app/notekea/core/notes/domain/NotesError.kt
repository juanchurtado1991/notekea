package app.notekea.core.notes.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate

sealed interface NotesError {
    /** Saving would overwrite an outside change made since the last read or save. */
    data class ChangedOnDisk(val path: String) : NotesError

    data object ClipboardImageUnreadable : NotesError

    data class ClipboardToolMissing(val tool: String) : NotesError

    data class DayUnclear(val day: CalendarDate, val notes: List<RelativePath>) : NotesError

    data class EntryMissing(val path: String) : NotesError

    data object HiddenName : NotesError

    data object InvalidName : NotesError

    data class NameTaken(val name: String) : NotesError

    data class OperationFailed(val path: String) : NotesError

    data class OpenFailed(val path: String) : NotesError

    data class PermissionDenied(val path: String) : NotesError

    data class Unreadable(val path: String) : NotesError

    data class RevealFailed(val path: String) : NotesError

    data class VaultMissing(val path: String) : NotesError
}
