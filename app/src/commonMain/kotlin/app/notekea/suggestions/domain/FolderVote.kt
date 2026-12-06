package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.RelatedNotes

/**
 * The folder a note belongs in, by the notes it links and the closest to it in meaning: the one most of them are in,
 * when at least [least] of them are and [share] tenths of those in a folder; none when they do not agree, as a wrong
 * folder is worse than none. Notes [isLeftOut] (daily notes, templates) do not vote.
 */
class FolderVote(
    private val voters: Int = VOTERS,
    private val least: Int = LEAST,
    private val share: Int = SHARE_TENTHS
) {
    fun of(related: RelatedNotes, isLeftOut: (RelativePath) -> Boolean): RelativePath? {
        val folders = (
            related.linked + related
                .related
                .take(n = voters)
                .map { it.path }
            )
            .distinct()
            .filterNot(isLeftOut)
            .mapNotNull { path ->
                path.parent?.takeUnless { it.isRoot }
            }

        val (folder, count) = folders
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.toPair() ?: return null

        val isAgreed = count >= least && count * TENTHS >= folders.size * share
        return folder.takeIf { isAgreed }
    }

    companion object {
        const val VOTERS = 5
        const val LEAST = 3
        const val SHARE_TENTHS = 6
        private const val TENTHS = 10
    }
}
