package app.notekea.core.notes.domain

/** A save replaces the file and Okio cannot carry these attributes over. */
interface NoteFileAttributes {
    fun copy(sourcePath: String, targetPath: String)
}
