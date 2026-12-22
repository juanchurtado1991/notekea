package app.notekea.core.notes.domain

/**
 * What a note's file keeps besides its text that a save must not reset: a save replaces the file, and Okio cannot carry
 * these over.
 */
interface NoteFileAttributes {
    /**
     * Copies permissions and creation time from [sourcePath] as far as the system allows; nothing when it does not
     * exist, and never fails a save.
     */
    fun copy(sourcePath: String, targetPath: String)
}
