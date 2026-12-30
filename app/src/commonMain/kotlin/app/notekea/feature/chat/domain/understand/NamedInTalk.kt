package app.notekea.feature.chat.domain.understand

import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.finish.TurnSources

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
