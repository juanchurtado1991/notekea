package app.notekea.core.notes.data

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import okio.FileSystem
import okio.IOException
import okio.Path

/** [NotesError.EntryMissing] only when the file is really gone: the JVM reports an unreadable file as not found too. */
internal fun FileSystem.readFailureOf(file: Path, path: RelativePath): NotesError = try {
    if (exists(file)) {
        NotesError.Unreadable(path.value)
    } else {
        NotesError.EntryMissing(path.value)
    }
} catch (_: IOException) {
    NotesError.Unreadable(path.value)
}
