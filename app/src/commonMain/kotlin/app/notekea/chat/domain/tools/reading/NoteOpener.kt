package app.notekea.chat.domain.tools.reading

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.AttachedTexts
import app.notekea.core.notes.domain.NoteTextCache

/**
 * A note opened by the name the model gave it, with the text of the documents attached to it; what a turn reads this
 * way is what a note it writes is written from ([ToolContext.reads]).
 */
internal class NoteOpener(noteTextCache: NoteTextCache) {
    private val attachedTexts = AttachedTexts(noteTextCache)

    /**
     * The note [name] names, noted as read, or only glanced at when [isRead] is false (an outline shows headings, not
     * what the note says); null when the vault has none or the name is a folder or a view.
     */
    suspend fun open(name: String, context: ToolContext, isRead: Boolean = true): OpenedNote? {
        val path = context.lookedNamed(name) ?: return null

        val note = context.notes.firstOrNull { it.file.path == path } ?: return null

        val read = attachedTexts.of(
            context.vaultPath,
            note,
            context.notes
        )

        val shown = path.nameWithoutExtension
        val reads = context.reads

        when {
            read.isUnreadable(path) -> reads.addEmpty(shown)
            read.text.isBlank() -> Unit
            isRead -> reads.add(path)
            else -> reads.glance(path)
        }

        return OpenedNote(note, shown, read)
    }
}
