package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite

/**
 * Sets a property of a note, adding it when the note has none, with the same patch as the properties view, so the
 * rest of the note stays byte for byte: a query's table, the Kanban board and the chat write through it. The note is
 * written only if it does not change meanwhile. Returns what was written, or null if nothing was.
 */
class SetPropertyUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase
) {
    private val patch = FrontmatterPatch()

    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        property: NoteProperty
    ): NoteRewrite? {
        val original = noteContentStore.read(vaultPath = vaultPath, path = path) ?: return null

        val document = NoteDocument.fromText(text = original)

        // The key as the note writes it (`Status` from Obsidian): set under another case it would be written twice.
        val written = FrontmatterBlocks
            .of(header = document.header)
            ?.blocks
            ?.firstOrNull { it.key.equals(other = property.key, ignoreCase = true) }
            ?.key

        val header = if (written != null) {
            patch.set(header = document.header, key = written, value = property.value)
        } else {
            patch.add(
                document.header,
                property.key,
                property.value,
                lineBreakOf(document = document)
            )
        }

        val rewrite = NoteRewrite(
            path = path,
            original = original,
            updated = document.copy(header = header).toText()
        )

        return applyLinkUpdates.ifUnchanged(vaultPath = vaultPath, rewrite = rewrite)
    }

    private fun lineBreakOf(document: NoteDocument): String =
        if (document.usesCrLf) StringPatterns.WINDOWS_NEW_LINE else StringPatterns.NEW_LINE
}
