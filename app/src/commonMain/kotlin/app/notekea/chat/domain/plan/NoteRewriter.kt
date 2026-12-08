package app.notekea.chat.domain.plan

import app.notekea.chat.domain.prompt.RewritePrompt
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache

/**
 * A note's own text written again as asked (`rewrite_note`): from its body alone, its properties kept by the writer
 * at Do it. A figure the note does not write fails it ([ActionProblem.NotBacked]): written again, nothing is added.
 */
internal class NoteRewriter(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache
) {
    suspend fun of(step: ActionStep, vaultPath: String, notes: Collection<NoteEntry>): NoteDraft {
        val path = step.notes.firstOrNull()
        val note = notes.firstOrNull { it.file.path == path }
        val unknown = ActionProblem.UnknownNote(name = path?.nameWithoutExtension.orEmpty())
        if (note == null) throw ComposeProblem(problem = unknown)

        val nothing = ActionProblem.NothingToRead(names = listOf(unknown.name))

        val body = noteTextCache
            .textsOf(vaultPath = vaultPath, notes = listOf(note))[note.file.path]
            ?.body
            ?.takeIf { it.isNotBlank() }
            ?: throw ComposeProblem(problem = nothing)

        val written = ReplyText.of(
            llmEngine = llmEngine,
            messages = RewritePrompt.messages(
                text = body,
                what = step.text.orEmpty()
            ),
            options = GenerationOptions(
                maxTokens = llmEngine.countTokens(text = body) * GROWTH + ROOM_TOKENS,
                temperature = 0f
            )
        ).trim()

        // Its figures are the note's: one more is a fact made up.
        val known = figuresOf(text = body)

        val isAdded = figuresOf(text = written).any {
            it !in known
        }

        if (written.isEmpty() || isAdded) throw ComposeProblem(problem = ActionProblem.NotBacked)

        return NoteDraft(
            path = note.file.path,
            text = written + "\n"
        )
    }

    // The numbers of a list the formatting makes ("1. ") are no figures of the note.
    private fun figuresOf(text: String): Set<String> = FIGURE
        .findAll(input = LIST_MARK.replace(input = text, replacement = ""))
        .map { figure ->
            figure.value.filter { it.isDigit() }
        }
        .toSet()

    private companion object {
        // Formatting adds marks and headings: room for twice the note and a little more.
        const val GROWTH = 2
        const val ROOM_TOKENS = 200
        val FIGURE = Regex(pattern = "\\d[\\d.,]*")
        val LIST_MARK = Regex(pattern = "(?m)^\\s*\\d+[.)]\\s")
    }
}
