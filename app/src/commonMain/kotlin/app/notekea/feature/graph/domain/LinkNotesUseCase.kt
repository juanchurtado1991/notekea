package app.notekea.feature.graph.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.text.NoteDocument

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
