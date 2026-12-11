package app.notekea.chat.domain.plan

import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.prompt.RewritePrompt
import app.notekea.core.domain.figures.BackedFigures
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteParts
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.OutlineFinder

/**
 * A note's own text written again as asked (`rewrite_note`), from its body, kept in [ActionStep.line] so Do it sees
 * whether the note changed since. What the note holds survives ([RewriteKept]), or [ActionProblem.NotKept].
 */
internal class NoteRewriter(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache
) {
    private val sections = NoteSections(outlineFinder = OutlineFinder())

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

        val drafted = partsOf(body = body)
            .map {
                rewrittenOf(
                    text = it,
                    what = step.text.orEmpty()
                )
            }
            .joinToString(separator = PARAGRAPH)

        // The lines that were only links or tags are put back: a table of the note kept its text, not its "[[Dune]]".
        val written = RewriteKept.restored(written = drafted, body = body)

        // No figure added, each link, picture, block id, tag and task as it was. A figure left out is shown on the
        // card, as the person may have asked for it: "sin los números de página" took "13" out of "Page 2 of 13",
        // and the contract was refused (the developer's feedback, 2026-12-10).
        val isKept =
            written.isNotEmpty() &&
                BackedFigures.missingIn(text = written, sources = listOf(body)).isEmpty() &&
                RewriteKept.isKept(written = written, body = body)

        if (!isKept) throw ComposeProblem(problem = ActionProblem.NotKept)

        return step.copy(
            dropped = BackedFigures.missingIn(text = body, sources = listOf(written)),
            line = body,
            content = listOf(
                NoteDraft(
                    path = note.file.path,
                    text = written + "\n"
                )
            )
        )
    }

    // The note in parts the context holds, each written again apart: a contract of 2,444 words was refused whole (the
    // developer's use of 2026-12-10). Its sections in order, as many in a part as fit.
    private suspend fun partsOf(body: String): List<String> {
        val tokens = llmEngine.countTokens(text = body)
        val room = ModelProfile.of(llmEngine = llmEngine).loopTokens / ROOM_SHARE
        if (tokens <= room) return listOf(body)

        val chars = body.length.toLong() * room / tokens

        return NoteParts.of(
            text = body,
            sections = sections.of(body = body),
            max = chars.toInt()
        )
    }

    private suspend fun rewrittenOf(text: String, what: String): String = RewriteKept.unwrapped(
        text = ReplyText.of(
            llmEngine = llmEngine,
            messages = RewritePrompt.messages(text = text, what = what),
            options = GenerationOptions(
                maxTokens = llmEngine.countTokens(text = text) * GROWTH + MORE_TOKENS,
                temperature = 0f
            )
        )
    )

    private companion object {
        // Formatting adds marks and headings: room for twice the note and a little more.
        const val GROWTH = 2
        const val MORE_TOKENS = 200

        // The note, twice that written, and the instructions fit in the context.
        const val ROOM_SHARE = 4
        const val PARAGRAPH = "\n\n"
    }
}
