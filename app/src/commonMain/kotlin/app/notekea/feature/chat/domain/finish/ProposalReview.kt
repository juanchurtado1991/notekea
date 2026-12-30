package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.frame.FramePrompts
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.YesNoMarks
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.writing.NoteProperties

/** The model marks each note: asked to name ones to drop, it names those to keep and empties the proposal. */
internal class ProposalReview(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    suspend fun review(state: TurnState, found: List<String>): List<String> {
        val notes = notesOf(state)
        if (notes.size !in MANY..MOST) return emptyList()

        val marks = marksOf(notes, state, found) ?: return emptyList()

        val unasked = notes.filterIndexed { at, _ ->
            marks["$ID${at + 1}"] == FramePrompts.NO
        }

        val saysNothing = unasked.isEmpty() || unasked.size == notes.size
        if (saysNothing) return emptyList()

        val dropped = unasked.map { noteOf(it, state) }.toSet()

        state.turn.work.drop {
            noteOf(name = it, state = state) in dropped
        }

        return dropped.map(RelativePath::withoutMarkdownExtension)
    }

    /** Told on the card: with so many notes, a wrong one is the hardest to see. */
    fun isLeftUndone(state: TurnState): Boolean {
        val isUnread = state.told.has(Told.MEMBERS_TOO_MANY) && !state.told.has(Told.MEMBERS_CHOSEN)
        return isUnread || notesOf(state).size > MOST
    }

    private suspend fun marksOf(
        notes: List<String>,
        state: TurnState,
        found: List<String>
    ): Map<String, String>? {
        val listed = notes
            .mapIndexed { at, name -> "$ID${at + 1} $name: ${heldBy(name, state)}" }
            .joinToString("\n")

        return YesNoMarks.of(
            llmEngine,
            modelJson,
            INSTRUCTIONS,
            "What was found:\n${found.joinToString("\n\n")}\n\nRequest: ${state.task.text}\n\nNotes:\n$listed",
            notes.indices.map { "$ID${it + 1}" }
        )
    }

    // A new note's sources are not reviewed: dropping them would empty the note.
    private fun notesOf(state: TurnState): List<String> = state
        .turn
        .work
        .changes
        .filter { it.kind != ActionKind.WRITE_FROM_NOTES }
        .flatMap {
            it.notes + listOfNotNull(it[ActionField.NOTE])
        }.distinctBy { noteOf(it, state) }

    private fun noteOf(name: String, state: TurnState): String = state.turn.noteNamed(name)?.value ?: name

    private fun heldBy(name: String, state: TurnState): String {
        val path = state.turn.noteNamed(name)

        val note = state.turn.notes.firstOrNull {
            it.file.path == path
        } ?: return "not in the vault"

        val properties = NoteProperties.of(note)

        val open = note.metadata.tasks.count { !it.isDone }

        val tasks = if (open > 0) listOf("$open open tasks") else emptyList()

        return (properties + tasks)
            .joinToString(separator = "; ")
            .ifEmpty { "no properties" }
    }

    private companion object {
        const val ID = "N"
        const val MANY = 2
        const val MOST = 40

        const val INSTRUCTIONS =
            """A person's request changes notes of their app. Each note below (N1, N2…) is one a change was prepared
for, with what it holds. Mark "yes" when the request asks to change that note, "no" when it does not: it does not meet
the request's condition, or it only lists or links the others (a reading list, a menu, a home page). Judge each note
alone. Reply with JSON, every note marked: {"N1":"yes","N2":"no"}"""
    }
}
