package app.notekea.chat.domain.understand

import app.notekea.chat.domain.finish.TurnSources
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

internal object NamedInTalk {
    fun routed(
        route: TurnRoute,
        task: String,
        notes: Collection<NoteEntry>,
        isFirst: Boolean
    ): TurnRoute {
        if (route.kind != WorkKind.TALK) return route
        val isChange = route.asked
            ?.changes
            .orEmpty()
            .isNotEmpty()

        val isNamed = isIn(
            task,
            notes,
            isFirst || isChange
        )

        return if (isNamed) route.copy(WorkKind.ORGANIZE) else route
    }

    fun isIn(task: String, notes: Collection<NoteEntry>, isTold: Boolean): Boolean {
        if (!isTold) return false

        val said = TextFolder.fold(task)

        // The whole name, word by word: "Plan B" is not named by "qué plan hay?".
        return notes.any { note ->
            val name = TextFolder.fold(note.file.path.nameWithoutExtension)
            name.any { it.isLetter() } && TurnSources.namedAt(answer = said, name = name) != null
        }
    }
}
