package app.notekea.chat.domain.replies

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath

/**
 * What the code alone finds to mend in the vault, a line each, so the model is given facts instead of guessing them.
 */
fun interface VaultFindings {
    /** The lines found in [notes] of the vault at [vaultPath], whose [texts] are given. */
    suspend fun of(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        texts: Map<RelativePath, NoteText>
    ): List<String>
}
