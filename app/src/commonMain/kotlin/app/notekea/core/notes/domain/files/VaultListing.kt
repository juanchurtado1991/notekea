package app.notekea.core.notes.domain.files

import app.notekea.core.common.files.RelativePath

data class VaultListing(
    val folders: Set<RelativePath>,
    val files: List<NoteFile>,
    val attachments: List<NoteFile> = emptyList()
)
