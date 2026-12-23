package app.notekea.graph.domain

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteRewrite

/**
 * Links two notes: `[[target]]` at the end of [source]'s body, as short as stays clear, or a Markdown link when it
 * cannot; written only if the note did not change meanwhile. Returns what was written, which [NoteRewrite.reversed]
 * takes back, or null.
 */
class LinkNotesUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase
) {
    suspend operator fun invoke(
        vaultPath: String,
        source: RelativePath,
        target: RelativePath,
        notes: Collection<RelativePath>
    ): NoteRewrite? {
        val original = noteContentStore.read(vaultPath, source) ?: return null

        val document = NoteDocument.fromText(original)
        val link = LinkResolver(notes).linkTo(target, source)

        val rewrite = NoteRewrite(
            source,
            original,
            document.withAppended(link).toText()
        )

        return applyLinkUpdates.ifUnchanged(vaultPath, rewrite)
    }
}
