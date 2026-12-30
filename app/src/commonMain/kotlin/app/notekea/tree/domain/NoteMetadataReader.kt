package app.notekea.tree.domain

import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath

interface NoteMetadataReader {
    /** NoteMetadata.NONE means no frontmatter; null means the file cannot be read now. */
    suspend fun read(vaultPath: String, path: RelativePath): NoteMetadata?
}
