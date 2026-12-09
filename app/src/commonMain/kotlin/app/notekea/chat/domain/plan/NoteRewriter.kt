package app.notekea.chat.domain.plan

import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.prompt.RewritePrompt
import app.notekea.core.domain.figures.BackedFigures
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache

/**
 * A note's own text written again as asked (`rewrite_note`), from its body, kept in [ActionStep.line] so Do it sees
 * whether the note changed since. What the note holds survives ([RewriteKept]), or [ActionProblem.NotKept].
 */
internal class NoteRewriter(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache
) {
    suspend fun of(step: ActionStep, vaultPath: String, notes: Collection<NoteEntry>): ActionStep {
        val note = notes.firstOrNull {
            it.file.path == step.notes.firstOrNull()
        }

        val name = step.notes.firstOrNull()?.nameWithoutExtension.orEmpty()
        if (note == null) throw ComposeProblem(problem = ActionProblem.UnknownNote(name = name))

        val body = noteTextCache
            .textsOf(vaultPath = vaultPath, notes = listOf(note))[note.file.path]
            ?.body
            ?.takeIf { it.isNotBlank() }
            ?: throw ComposeProblem(problem = ActionProblem.NothingToRead(names = listOf(name)))

        // Written whole in one call, a note the context cannot hold three times over is refused, not cut.
        val tokens = llmEngine.countTokens(text = body)
        val room = ModelProfile.of(llmEngine = llmEngine).loopTokens / ROOM_SHARE

        val tooLong = ActionProblem.TextTooLong(words = body.split(SPACE).size)
        if (tokens > room) throw ComposeProblem(problem = tooLong)

        val drafted = RewriteKept.unwrapped(
            text = ReplyText.of(
                llmEngine = llmEngine,
                messages = RewritePrompt.messages(
                    text = body,
                    what = step.text.orEmpty()
                ),
                options = GenerationOptions(
                    maxTokens = tokens * GROWTH + MORE_TOKENS,
                    temperature = 0f
                )
            )
        )

        // The lines that were only links or tags are put back: a table of the note kept its text, not its "[[Dune]]".
        val written = RewriteKept.restored(written = drafted, body = body)

        // Every figure kept and none added, each link, picture, block id, tag and task as it was.
        val isKept =
            written.isNotEmpty() &&
                BackedFigures.missingIn(text = written, sources = listOf(body)).isEmpty() &&
                BackedFigures.missingIn(text = body, sources = listOf(written)).isEmpty() &&
                RewriteKept.isKept(written = written, body = body)

        if (!isKept) throw ComposeProblem(problem = ActionProblem.NotKept)

        return step.copy(
            line = body,
            content = listOf(
                NoteDraft(
                    path = note.file.path,
                    text = written + "\n"
                )
            )
        )
    }

    private companion object {
        // Formatting adds marks and headings: room for twice the note and a little more.
        const val GROWTH = 2
        const val MORE_TOKENS = 200

        // The note, twice that written, and the instructions fit in the context.
        const val ROOM_SHARE = 4
        val SPACE = Regex(pattern = "\\s+")
    }
}
