package app.notekea.chat.domain.finish

import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase

/**
 * A link joins notes related in meaning: the target is among the note's related notes, as the Related panel finds
 * them ([FindRelatedNotesUseCase]), at [MIN_SCORE] or closer, or the note links it already. With no index to read,
 * the link is not judged and stays, and so does one to what the index does not hold.
 */
class RelatedLinkCheck(
    private val findRelated: FindRelatedNotesUseCase,
    private val noteTextCache: NoteTextCache
) : LinkCheck {
    override suspend fun isRelated(
        vault: ProposalVault,
        note: RelativePath,
        target: RelativePath
    ): Boolean {
        val isItself = !LinkCheck.NOT_ITSELF.isRelated(vault, note, target)
        if (isItself) return false

        // A chart, or a note this proposal makes, has no meaning in the index to be compared by.
        val isKnown = vault.notes.any { it.file.path == target }
        if (!isKnown) return true

        val entry = vault.notes.firstOrNull { it.file.path == note } ?: return true

        val text = noteTextCache.bodyOf(vault.path, entry) ?: return true

        val found = findRelated(
            vault.path,
            note,
            text,
            vault.notes.map { it.file.path }
        ).valueOrNull() ?: return true

        val isClose = found.related.any {
            it.path == target && it.score >= MIN_SCORE
        }

        return target in found.linked || isClose
    }

    private companion object {
        // With the bundled embedding model, related notes (a budget meeting and its project) score above this and
        // unrelated ones (iPhone repair and RAM prices) below it.
        const val MIN_SCORE = 0.70f
    }
}
