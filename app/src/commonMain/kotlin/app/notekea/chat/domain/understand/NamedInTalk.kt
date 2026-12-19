package app.notekea.chat.domain.understand

import app.notekea.chat.domain.finish.TurnSources
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether a message routed as talk is about a note all the same: it writes a note's whole name and either opens the
 * chat or asks a change, as the request was read. "pensandolo bien dune es un 4" asks one; "gracias por lo de Dune"
 * after an answer is still talk.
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
        val isChange = route.asked?.changes.orEmpty().isNotEmpty()

        val isNamed = isIn(
            task = task,
            notes = notes,
            isTold = isFirst || isChange
        )

        return if (isNamed) route.copy(kind = WorkKind.ORGANIZE) else route
    }

    /** Whether [task] writes a note's whole name, when it opens the chat or asks a change ([isTold]). */
    fun isIn(task: String, notes: Collection<NoteEntry>, isTold: Boolean): Boolean {
        if (!isTold) return false

        val said = TextFolder.fold(text = task)

        // The whole name, word by word: "Plan B" is not named by "qué plan hay?", nor a day's note by its year.
        return notes.any { note ->
            val name = TextFolder.fold(text = note.file.path.nameWithoutExtension)
            name.any { it.isLetter() } && TurnSources.namedAt(answer = said, name = name) != null
        }
    }
}
