package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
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
 * Rewrites a note's own text as asked (`rewrite_note`), kept in [ActionStep.line] so Do it sees whether the note
 * changed since; what the note holds must survive ([RewriteKept]), else [ActionProblem.NotKept].
 */
internal class NoteRewriter(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache
) {
    private val sections = NoteSections(OutlineFinder())

    suspend fun of(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep> = emptyList()
    ): ActionStep {
        val path = step.notes.firstOrNull()
        val name = path?.nameWithoutExtension.orEmpty()
        val note = path?.let { PlanPaths.noteAt(it, earlier, notes) }
        if (note == null) throw ComposeProblem(ActionProblem.UnknownNote(name))

        val body = noteTextCache
            .bodyOf(vaultPath, note)
            ?.takeIf { it.isNotBlank() }
            ?: throw ComposeProblem(ActionProblem.NothingToRead(listOf(name)))

        val parts = partsOf(body)

        val drafted = parts
            .mapIndexed { index, part ->
                val place = if (parts.size > 1) index + 1 to parts.size else null

                val rewritten = keptOf(
                    part,
                    step,
                    place
                )

                // A part left out or cut short by the reply's limit is text lost, which no figure may show: of a note
                // in parts, one written in under half its length is refused.
                val isWhole = place == null || rewritten.length * SHORTEST_SHARE >= part.trim().length

                if (!isWhole) throw ComposeProblem(ActionProblem.NotKept)
                rewritten
            }.joinToString(PARAGRAPH)

        // The lines that were only links or tags are put back: a table of the note kept its text, not its "[[Dune]]".
        val written = RewriteKept.restored(
            RewriteKept.boxed(drafted, body),
            body
        )

        // No figure added, each link, picture, block id, tag and task as it was. A figure left out is shown on the
        // card, as the person may have asked for it: "sin los números de página" takes "13" out of "Page 2 of 13".
        // A rewrite whose only change was its boxes, put back as they were, changes nothing: said, never shown as done.
        val isUndone = written.trim() == body.trim() && drafted.trim() != body.trim()

        val isKept =
            written.isNotEmpty() &&
                !isUndone &&
                BackedFigures.missingIn(written, listOf(body)).isEmpty() &&
                RewriteKept.isKept(written, body) &&
                lostIn(written, body, step).isEmpty()

        if (!isKept) throw ComposeProblem(ActionProblem.NotKept)

        return step.copy(
            dropped = BackedFigures.missingIn(body, listOf(written)),
            line = body,
            content = listOf(
                NoteDraft(
                    path,
                    written + "\n"
                )
            )
        )
    }

    // The note in parts the context holds, each written again apart, as a long contract is too long whole. Its
    // sections in order, as many in a part as fit.
    private suspend fun partsOf(body: String): List<String> {
        val tokens = llmEngine.countTokens(body)
        val room = ModelProfile.of(llmEngine = llmEngine).loopTokens / ROOM_SHARE
        if (tokens <= room) return listOf(body)

        val chars = body.length.toLong() * room / tokens

        return NoteParts.of(
            body,
            sections.of(body),
            chars.toInt()
        )
    }

    // A part's text written again, and once more when it left sentences out, named this time, rather than refused.
    private suspend fun keptOf(text: String, step: ActionStep, place: Pair<Int, Int>?): String {
        val first = rewrittenOf(text, step.text.orEmpty(), place)

        val lost = lostIn(first, text, step)
        if (lost.isEmpty()) return first

        val second = rewrittenOf(text, step.text.orEmpty(), place, lost)

        // Left out again, the rest of the note is not written: the rewrite is refused.
        if (lostIn(second, text, step).isNotEmpty()) {
            throw ComposeProblem(ActionProblem.NotKept)
        }

        return second
    }

    // None of a translation, whose sentences are in other words.
    private fun lostIn(written: String, body: String, step: ActionStep): List<String> =
        if (step.isTranslated) emptyList() else KeptSentences.lostIn(written, body)

    // A part's text written again; [place] is its number and the parts' count when the note has several. A part that
    // is a code block keeps its fence.
    private suspend fun rewrittenOf(
        text: String,
        what: String,
        place: Pair<Int, Int>?,
        lost: List<String> = emptyList()
    ): String {
        val reply = ReplyText.of(
            llmEngine,
            RewritePrompt.messages(text, what, place, lost),
            GenerationOptions(
                llmEngine.countTokens(text = text) * GROWTH + MORE_TOKENS,
                0f
            )
        )

        val isFenced = RewriteKept.unwrapped(text = text) != text.trim()
        return if (isFenced) reply.trim() else RewriteKept.unwrapped(reply)
    }

    private companion object {
        // Formatting adds marks and headings: room for twice the note and a little more.
        const val GROWTH = 2
        const val MORE_TOKENS = 200

        // The note, twice that written, and the instructions fit in the context.
        const val ROOM_SHARE = 4
        const val PARAGRAPH = "\n\n"

        // A part written in less than half its length lost some of it.
        const val SHORTEST_SHARE = 2
    }
}
