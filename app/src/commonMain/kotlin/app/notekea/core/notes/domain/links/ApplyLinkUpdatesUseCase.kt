package app.notekea.core.notes.domain.links

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.RelativePath

/**
 * Writes planned link updates, and every other rewrite of a note made from its text as read ([ifUnchanged]). A note
 * is rewritten only if its text is still exactly what was planned from: a note edited meanwhile (in Notekea, another
 * app or a sync) is skipped and reported, never overwritten.
 */
class ApplyLinkUpdatesUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(vaultPath: String, rewrites: List<NoteRewrite>): LinkUpdateResult {
        val updated = mutableListOf<RelativePath>()
        val skipped = mutableListOf<RelativePath>()
        val originals = mutableMapOf<RelativePath, String>()

        rewrites.forEach { rewrite ->
            val isUnchanged = noteContentStore.read(
                vaultPath = vaultPath,
                path = rewrite.path
            ) == rewrite.original

            val written = isUnchanged &&
                noteContentStore.write(
                    vaultPath = vaultPath,
                    path = rewrite.path,
                    content = rewrite.updated
                ) is Outcome.Success

            if (written) {
                updated += rewrite.path
                originals.getOrPut(key = rewrite.path) { rewrite.original }
            } else {
                skipped += rewrite.path
            }
        }

        return LinkUpdateResult(updated = updated, skipped = skipped, originals = originals)
    }

    /**
     * One note's [rewrite] written only while the note is as it was read: the rewrite, which [NoteRewrite.reversed]
     * takes back, or null when the note changed meanwhile or could not be written.
     */
    suspend fun ifUnchanged(
        vaultPath: String,
        rewrite: NoteRewrite
    ): NoteRewrite? = rewrite.takeIf {
        it.path in invoke(vaultPath = vaultPath, rewrites = listOf(it)).updated
    }
}
