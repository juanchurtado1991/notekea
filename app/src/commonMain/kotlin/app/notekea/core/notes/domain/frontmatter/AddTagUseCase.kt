package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.NoteRewrite

/**
 * Adds a tag to the tags a note writes now, read from its text, not an index that may be behind it, under their key
 * in any case (`Tags`): two tags added in a plan both stay. Written through [setProperty]; null when the note has the
 * tag or nothing was written.
 */
class AddTagUseCase(
    private val noteContentStore: NoteContentStore,
    private val setProperty: SetPropertyUseCase
) {
    suspend operator fun invoke(vaultPath: String, path: RelativePath, tag: String): NoteRewrite? {
        val original = noteContentStore.read(vaultPath, path) ?: return null

        val block = FrontmatterBlocks
            .of(NoteDocument.fromText(original).header)
            ?.blockNamed(key = KnownProperty.TAGS.key)

        val held = when (val value = block?.let { FrontmatterReader().valueOf(it) }) {
            is PropertyValue.Items -> value.items
            is PropertyValue.Text -> listOf(value.text)
            else -> emptyList()
        }.filter { it.isNotBlank() }

        if (held.any { it.equals(tag, true) }) return null

        return setProperty(
            vaultPath,
            path,
            NoteProperty(
                block?.key ?: KnownProperty.TAGS.key,
                PropertyValue.Items(held + tag)
            )
        )
    }
}
