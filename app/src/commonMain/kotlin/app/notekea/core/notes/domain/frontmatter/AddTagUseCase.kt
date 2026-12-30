package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.RewriteProblem
import app.notekea.core.notes.domain.text.NoteDocument

/** Reads tags from the current text, not a lagging index, so two adds in a row both stay. */
class AddTagUseCase(private val noteContentStore: NoteContentStore, private val setProperty: SetPropertyUseCase) {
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
            ?.blockNamed(KnownProperty.TAGS.key)

        val value = block?.let { reader.valueOf(it) }
        if (value is PropertyValue.Other) return Outcome.Failure(RewriteProblem.Unreadable)
        val held = (value as? PropertyValue.Items)?.items.orEmpty().filter { it.isNotBlank() }

        if (held.any { it.equals(tag, true) }) return Outcome.Success(null)

        return setProperty.written(
            vaultPath,
            path,
            NoteProperty(KnownProperty.TAGS.key, PropertyValue.Items(held + tag))
        )
    }
}
