package app.notekea.feature.tree.domain.watch

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NoteMetadata

interface NoteMetadataReader {
    /** NoteMetadata.NONE means no frontmatter; null means the file cannot be read now. */
    suspend fun read(vaultPath: String, path: RelativePath): NoteMetadata?
}
