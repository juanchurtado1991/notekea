package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * [textTags] and [tasks] come from the text; [title] is null when the frontmatter has none. A note without readable
 * frontmatter gets [NONE] and still appears.
 */
data class NoteMetadata(
    val tags: List<String>,
    val aliases: List<String>,
    val title: String?,
    val textTags: List<String> = emptyList(),
    val properties: List<NoteProperty> = emptyList(),
    val tasks: List<NoteTask> = emptyList()
) {
    companion object {
        val NONE = NoteMetadata(emptyList(), emptyList(), null)
    }
}
