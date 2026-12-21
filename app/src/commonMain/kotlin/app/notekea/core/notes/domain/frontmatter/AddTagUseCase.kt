package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.NoteRewrite

/**
 * Adds a tag to the tags a note writes now, read from its text and not from an index that may be behind it: two
 * tags added to one note in a plan both stay. The tags are written through [setProperty], under their key as the
 * note writes it. Returns what was written, or null when the note has the tag or nothing was written.
 */
class AddTagUseCase(
    private val noteContentStore: NoteContentStore,
    private val setProperty: SetPropertyUseCase
) {
    suspend operator fun invoke(vaultPath: String, path: RelativePath, tag: String): NoteRewrite? {
        val original = noteContentStore.read(vaultPath = vaultPath, path = path) ?: return null

        val block = FrontmatterBlocks
            .of(header = NoteDocument.fromText(text = original).header)
            ?.blockOf(key = KnownProperty.TAGS.key)

        val held = when (val value = block?.let { FrontmatterReader().valueOf(block = it) }) {
            is PropertyValue.Items -> value.items
            is PropertyValue.Text -> listOf(value.text)
            else -> emptyList()
        }.filter { it.isNotBlank() }

        if (held.any { it.equals(other = tag, ignoreCase = true) }) return null

        return setProperty(
            vaultPath = vaultPath,
            path = path,
            property = NoteProperty(
                key = block?.key ?: KnownProperty.TAGS.key,
                value = PropertyValue.Items(items = held + tag)
            )
        )
    }
}
