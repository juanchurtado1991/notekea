package app.notekea.chat.domain.loop.route

import app.notekea.chat.domain.loop.end.TurnSources
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether a message routed as talk is about a note all the same: it writes a note's whole name and either opens the
 * chat or gives a figure. "pensandolo bien dune es un 4" was talked about, and told "He registrado que dune es un 4"
 * with nothing changed (practice, 2026-12-18); "gracias por lo de Dune" after an answer is still talk.
 */
internal object NamedInTalk {
    /** [route] as the work of a change when its talk names a note, which may still end in a plain answer. */
    fun routed(
        route: TurnRoute,
        task: String,
        notes: Collection<NoteEntry>,
        isFirst: Boolean
    ): TurnRoute {
        if (route.kind != WorkKind.TALK) return route
        val isNamed = isIn(task = task, notes = notes, isFirst = isFirst)
        return if (isNamed) route.copy(kind = WorkKind.ORGANIZE) else route
    }

    fun isIn(task: String, notes: Collection<NoteEntry>, isFirst: Boolean): Boolean {
        val isTold = isFirst || task.any { it.isDigit() }
        if (!isTold) return false

        val said = TextFolder.fold(text = task)

        // The whole name, word by word: "Plan B" is not named by "qué plan hay?", nor a day's note by its year.
        return notes.any { note ->
            val name = TextFolder.fold(text = note.file.path.nameWithoutExtension)
            name.any { it.isLetter() } && TurnSources.namedAt(answer = said, name = name) != null
        }
    }
}
