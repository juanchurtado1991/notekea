package app.notekea.feature.chat.domain.tools.reading

import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.writing.AttachedTexts

internal class NoteOpener(noteTextCache: NoteTextCache) {
    private val attachedTexts = AttachedTexts(noteTextCache)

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
