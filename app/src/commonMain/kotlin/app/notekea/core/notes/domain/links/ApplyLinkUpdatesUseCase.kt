package app.notekea.core.notes.domain.links

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NotesError

/**
 * Writes planned rewrites only if each note's text is still exactly what they were planned from; a note edited
 * meanwhile is skipped and reported, never overwritten.
 */
class ApplyLinkUpdatesUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(vaultPath: String, rewrites: List<NoteRewrite>): LinkUpdateResult {
        val (written, skipped) = rewrites.partition { writeIfUnchanged(vaultPath, it) is Outcome.Success }
        return LinkUpdateResult(written.map { it.path }, skipped.map { it.path })
    }

    /**
     * The written rewrite, which [NoteRewrite.reversed] takes back, or null when the note changed meanwhile or could
     * not be written.
     */
    suspend fun ifUnchanged(
        vaultPath: String,
        rewrite: NoteRewrite
    ): NoteRewrite? = writeIfUnchanged(vaultPath, rewrite).valueOrNull()

    /** As [ifUnchanged], telling why nothing was written. */
    suspend fun writeIfUnchanged(
        vaultPath: String,
        rewrite: NoteRewrite
    ): Outcome<NoteRewrite, RewriteProblem> {
        val written = noteContentStore.replace(
            vaultPath,
            rewrite.path,
            rewrite.original,
            rewrite.updated
        )

        return when (written.errorOrNull()) {
            null -> Outcome.Success(rewrite)
            is NotesError.OperationFailed -> Outcome.Failure(RewriteProblem.NotWritten)
            else -> Outcome.Failure(RewriteProblem.Changed)
        }
    }
}
