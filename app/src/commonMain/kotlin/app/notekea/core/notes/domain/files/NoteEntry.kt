package app.notekea.core.notes.domain.files

import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteMetadata

data class NoteEntry(val file: NoteFile, val metadata: NoteMetadata) {
    val folders: List<String>
        get() = file.path.ancestors
            .map { it.value }
            .toList()

    val allTags: List<String>
        get() = metadata.tags + metadata.textTags

    fun hasTag(tag: String): Boolean {
        val wanted = MarkdownSyntax.tagNameOf(tag.trim())
        return allTags.any { MarkdownSyntax.isTagUnder(it, wanted) }
    }
}
