package app.notekea.core.notes.domain

import app.notekea.core.domain.time.CalendarDate

/** Expected failures while reading or changing a vault's notes. */
sealed interface NotesError {
    /** The note changed outside Notekea since the editor last read or saved it, so saving would overwrite that. */
    data class ChangedOnDisk(val path: String) : NotesError

    /** The clipboard offers a copied image but did not give it in time. */
    data object ClipboardImageUnreadable : NotesError

    /** A copied image can only be read on this desktop with [tool], which is not installed. */
    data class ClipboardToolMissing(val tool: String) : NotesError

    /** [notes] may be [day]'s note, their names not read for certain: none is made beside them without asking. */
    data class DayUnclear(
        val day: CalendarDate,
        val notes: List<RelativePath>
    ) : NotesError

    /** Moved or deleted outside Notekea before the action ran. */
    data class EntryMissing(val path: String) : NotesError

    /** A name starting with a dot would hide the entry from the tree (and from Obsidian). */
    data object HiddenName : NotesError

    /** Not valid on every supported system: empty, `..`, too long, or with `/ \ : * ? " < > |`. */
    data object InvalidName : NotesError

    data class NameTaken(val name: String) : NotesError

    /** Read-only disk, permissions, file in use… */
    data class OperationFailed(val path: String) : NotesError

    data class OpenFailed(val path: String) : NotesError

    data class PermissionDenied(val path: String) : NotesError

    /** Not readable as text: a disk error, an encoding other than UTF-8, never rewritten, or a file too large. */
    data class Unreadable(val path: String) : NotesError

    data class RevealFailed(val path: String) : NotesError

    data class VaultMissing(val path: String) : NotesError
}
