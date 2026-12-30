package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.common.Outcome
import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.RewriteProblem
import app.notekea.core.notes.domain.text.NoteDocument

class SetPropertyUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase
) {
    private val patch = FrontmatterPatch()

    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        property: NoteProperty
    ): NoteRewrite? = written(vaultPath, path, property).valueOrNull()

    suspend fun written(
        vaultPath: String,
        path: RelativePath,
        property: NoteProperty,
        isStale: (text: String) -> Boolean = { false }
    ): Outcome<NoteRewrite, RewriteProblem> {
        val original = noteContentStore.read(vaultPath, path)
            ?: return Outcome.Failure(RewriteProblem.Changed)

        if (isStale(original)) return Outcome.Failure(RewriteProblem.ValueChanged)

        val document = NoteDocument.fromText(original)

        // Use the key as the note writes it, or the property would be written twice.
        val written = FrontmatterBlocks
            .of(document.header)
            ?.blockNamed(key = property.key)
            ?.key

        val header = if (written != null) {
            patch.set(document.header, written, property.value)
        } else {
            patch.add(
                document.header,
                property.key,
                property.value,
                lineBreakOf(document)
            )
        }

        val rewrite = NoteRewrite(
            path,
            original,
            document.copy(header).toText()
        )

        return applyLinkUpdates.writeIfUnchanged(vaultPath, rewrite)
    }

    private fun lineBreakOf(document: NoteDocument): String =
        if (document.usesCrLf) StringPatterns.WINDOWS_NEW_LINE else StringPatterns.NEW_LINE
}
