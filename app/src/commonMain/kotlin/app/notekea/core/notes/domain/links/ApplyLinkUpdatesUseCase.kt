package app.notekea.core.notes.domain.links

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore

/** Writes only if the note is unchanged since planning; otherwise it is skipped, never overwritten. */
class ApplyLinkUpdatesUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(vaultPath: String, rewrites: List<NoteRewrite>): LinkUpdateResult {
        val (written, skipped) = rewrites.partition { writeIfUnchanged(vaultPath, it) is Outcome.Success }
        return LinkUpdateResult(written.map { it.path }, skipped.map { it.path })
    }

    suspend fun ifUnchanged(
        vaultPath: String,
        rewrite: NoteRewrite
    ): NoteRewrite? = writeIfUnchanged(vaultPath, rewrite).valueOrNull()

    suspend fun writeIfUnchanged(vaultPath: String, rewrite: NoteRewrite): Outcome<NoteRewrite, RewriteProblem> {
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
