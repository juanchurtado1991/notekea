package app.notekea.core.notes.domain

/** Visible folders (the vault excluded), Markdown files and other files ([attachments]), without reading content. */
data class VaultListing(
    val folders: Set<RelativePath>,
    val files: List<NoteFile>,
    val attachments: List<NoteFile> = emptyList()
)
