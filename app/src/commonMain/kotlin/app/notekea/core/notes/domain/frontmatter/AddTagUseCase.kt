package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.RewriteProblem

/**
 * Adds a tag to those the note's text holds now, not an index that may lag, under the key they are read from
 * (`tag` or `Tags` too), so two tags added in a row both stay. Null when the note has the tag already; tags written in
 * a way only the source can edit are left as they are.
 */
class AddTagUseCase(
    private val noteContentStore: NoteContentStore,
    private val setProperty: SetPropertyUseCase
) {
    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        tag: String
    ): Outcome<NoteRewrite?, RewriteProblem> {
        val original = noteContentStore.read(vaultPath, path)
            ?: return Outcome.Failure(RewriteProblem.Changed)

        val reader = FrontmatterReader()

        val block = FrontmatterBlocks
            .of(NoteDocument.fromText(original).header)
            ?.let { reader.tagsBlockOf(it) }

        val value = block?.let { reader.valueOf(it) }
        if (value is PropertyValue.Other) return Outcome.Failure(RewriteProblem.Unreadable)
        val held = (value as? PropertyValue.Items)?.items.orEmpty().filter { it.isNotBlank() }

        if (held.any { it.equals(tag, true) }) return Outcome.Success(null)

        return setProperty.written(
            vaultPath,
            path,
            NoteProperty(
                block?.key ?: KnownProperty.TAGS.key,
                PropertyValue.Items(held + tag)
            )
        )
    }
}
