package app.notekea.chat.domain.agent

import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase

/**
 * A link joins notes related in meaning: the target is among the note's related notes, as the Related panel finds
 * them ([FindRelatedNotesUseCase]), at [MIN_SCORE] or closer, or the note links it already. "Reparación de iPhone →
 * Precios de la RAM" was proposed among six unrelated notes (the developer, 2026-12-14). With no index to read, the
 * link is not judged and stays.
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
        if (!LinkCheck.NOT_ITSELF.isRelated(vault = vault, note = note, target = target)) return false

        val entry = vault.notes.firstOrNull { it.file.path == note } ?: return true

        val text = noteTextCache.textsOf(
            vaultPath = vault.path,
            notes = listOf(entry)
        )[note]?.body ?: return true

        val found = findRelated(
            vaultPath = vault.path,
            note = note,
            text = text,
            notes = vault.notes.map { it.file.path }
        ).valueOrNull() ?: return true

        return target in found.linked || found.related.any { it.path == target && it.score >= MIN_SCORE }
    }

    private companion object {
        // Measured 2026-12-14 with the bundled granite-embedding-107m on two vaults: related notes (a budget meeting
        // and its project, recipes, GPUs and RAM prices) scored 0.72 to 0.88; unrelated ones (iPhone repair and RAM
        // prices, Python's docs and Qwen) 0.45 to 0.69.
        const val MIN_SCORE = 0.70f
    }
}
