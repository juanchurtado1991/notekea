package app.notekea.chat.domain.tools.reading

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.AttachedTexts
import app.notekea.core.notes.domain.NoteTextCache

/**
 * Opens a note by the name the model gave, with its attached documents' text; what it reads is what a note the turn
 * writes is written from ([ToolContext.reads]).
 */
internal class NoteOpener(noteTextCache: NoteTextCache) {
    private val attachedTexts = AttachedTexts(noteTextCache)

    /**
     * The note [name] names, marked as read, or only glanced at when [isRead] is false; null when the vault has none or
     * the name is a folder or a view.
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

        if (read.isUnreadable(path)) reads.addEmpty(shown)

        when {
            read.text.isBlank() -> reads.addBlank(path)
            isRead -> reads.add(path, read.text)
            else -> reads.glance(path)
        }

        return OpenedNote(note, shown, read)
    }
}
