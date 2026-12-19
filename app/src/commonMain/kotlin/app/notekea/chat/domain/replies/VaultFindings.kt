package app.notekea.chat.domain.replies

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath

/**
 * What the code alone finds to mend in the vault, for a summary asked how the vault could be better: a line each. The
 * 12B asked for suggestions gave a note with text as empty and a budget line as wrong (fresh 25, 2026-12-13): what it
 * is given is true.
 */
fun interface VaultFindings {
    /** The lines found today in the [notes] of the vault at [vaultPath], whose [texts] are given. */
    suspend fun of(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        texts: Map<RelativePath, NoteText>
    ): List<String>

    companion object {
        /** The most notes a vault has for what the app finds in it to be told; a bigger one is not read whole. */
        const val MOST_NOTES = 1000
    }
}
