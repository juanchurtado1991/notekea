package app.notekea.core.notes.domain.links

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.RelativePath

/**
 * Writes planned rewrites only if each note's text is still exactly what they were planned from; a note edited
 * meanwhile is skipped and reported, never overwritten.
 */
class ApplyLinkUpdatesUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(vaultPath: String, rewrites: List<NoteRewrite>): LinkUpdateResult {
        val updated = mutableListOf<RelativePath>()
        val skipped = mutableListOf<RelativePath>()
        val originals = mutableMapOf<RelativePath, String>()

        rewrites.forEach { rewrite ->
            val written = writeIfUnchanged(vaultPath, rewrite)

            if (written is Outcome.Success) {
                updated += rewrite.path
                originals.getOrPut(rewrite.path) { rewrite.original }
            } else {
                skipped += rewrite.path
            }
        }

        return LinkUpdateResult(updated, skipped, originals)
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
        val now = noteContentStore.read(vaultPath, rewrite.path)

        if (now != rewrite.original) return Outcome.Failure(RewriteProblem.Changed)

        val written = noteContentStore.write(
            vaultPath,
            rewrite.path,
            rewrite.updated
        )

        return if (written is Outcome.Success) {
            Outcome.Success(rewrite)
        } else {
            Outcome.Failure(RewriteProblem.NotWritten)
        }
    }
}
