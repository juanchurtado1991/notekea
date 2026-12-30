package app.notekea.feature.chat.domain.replies

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.text.NoteText

fun interface VaultFindings {
    suspend fun of(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        texts: Map<RelativePath, NoteText>
    ): List<String>
}
