package app.notekea.chat.domain.loop

import app.notekea.chat.domain.plan.LineEdit
import app.notekea.core.notes.domain.RelativePath

/**
 * The lines of a note a change to one of them could equally be about, found by the code when the change is proposed
 * (the review of 2026-11-29, point 3): those that write every word, date, time or code of the task the changed line
 * writes, so nothing the task says tells them apart. Two or more are asked about, without the model marking them.
 */
internal object LineRivals {
    /** The shown lines of [text] as meant as [line], when two or more are; none otherwise. */
    fun of(
        task: String,
        note: RelativePath,
        line: String,
        text: String
    ): List<String> {
        val entries = NoteEntries.of(text = text)
        val wanted = LineEdit.textOf(line = line)

        val changed = entries.firstOrNull { entry ->
            LineEdit.textOf(line = entry.line) == wanted
        } ?: return emptyList()

        val rivals = EntryRivals.of(
            task = task,
            note = note.nameWithoutExtension,
            marked = changed.line,
            entries = entries.map { it.line }
        )

        val shown = entries.associate {
            it.line to it.shown
        }

        return rivals
            .takeIf {
                it.size >= 2
            }
            ?.mapNotNull {
                shown[it]
            }
            .orEmpty()
    }
}
