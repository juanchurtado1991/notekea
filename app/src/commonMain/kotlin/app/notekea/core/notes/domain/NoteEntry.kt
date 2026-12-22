package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.MarkdownSyntax

data class NoteEntry(
    val file: NoteFile,
    val metadata: NoteMetadata
) {
    /** The nearest first, without the vault's root. */
    val folders: List<String>
        get() = generateSequence(file.path.parent) { it.parent }
            .filterNot { it.isRoot }
            .map { it.value }
            .toList()

    /** In its frontmatter and its text. */
    val allTags: List<String>
        get() = metadata.tags + metadata.textTags

    /** Whether it has [tag] or a tag nested under it, ignoring case, with or without the `#`. */
    fun hasTag(tag: String): Boolean {
        val wanted = MarkdownSyntax.tagNameOf(tag.trim())
        return allTags.any { MarkdownSyntax.isTagUnder(it, wanted) }
    }
}
