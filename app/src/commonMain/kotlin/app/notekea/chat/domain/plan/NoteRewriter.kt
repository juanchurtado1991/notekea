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
 * whether the note changed since, with what the card's earlier steps take in ([FoldedSteps]). What it holds survives
 * ([RewriteKept]), or [ActionProblem.NotKept].
 */
internal class NoteRewriter(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache
) {
    private val sections = NoteSections(outlineFinder = OutlineFinder())

    suspend fun of(
        step: ActionStep,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        earlier: List<ActionStep> = emptyList()
    ): ActionStep {
        val note = notes.firstOrNull {
            it.file.path == step.notes.firstOrNull()
        }

        val name = step.notes.firstOrNull()?.nameWithoutExtension.orEmpty()
        if (note == null) throw ComposeProblem(problem = ActionProblem.UnknownNote(name = name))

        val nothing = ComposeProblem(problem = ActionProblem.NothingToRead(names = listOf(name)))

        val now = noteTextCache
            .textsOf(vaultPath = vaultPath, notes = listOf(note))[note.file.path]
            ?.body
            ?: throw nothing

        // Written from the note as the card's earlier steps leave it; Do it checks the note against it as it is now.
        val body = FoldedSteps
            .bodyOf(body = now, note = note.file.path, earlier = earlier)
            .takeIf { it.isNotBlank() }
            ?: throw nothing

        val parts = partsOf(body = body)

        val drafted = parts
            .mapIndexed { index, part ->
                val place = if (parts.size > 1) index + 1 to parts.size else null

                val rewritten = keptOf(
                    text = part,
                    what = step.text.orEmpty(),
                    place = place
                )

                // A part left out or cut short by the reply's limit is text lost, which no figure may show: of a note
                // in parts, one written in under half its length is refused (the review of 2026-12-11).
                val isWhole =
                    place == null || rewritten.length * SHORTEST_SHARE >= part.trim().length

                if (!isWhole) throw ComposeProblem(problem = ActionProblem.NotKept)
                rewritten
            }
            .joinToString(separator = PARAGRAPH)

        // The lines that were only links or tags are put back: a table of the note kept its text, not its "[[Dune]]".
        val written = RewriteKept.restored(
            written = RewriteKept.boxed(written = drafted, body = body),
            body = body
        )

        // No figure added, each link, picture, block id, tag and task as it was. A figure left out is shown on the
        // card, as the person may have asked for it: "sin los números de página" took "13" out of "Page 2 of 13",
        // and the contract was refused (the developer's feedback, 2026-12-10).
        // A rewrite whose only change was its boxes, put back as they were, changes nothing: said, never shown as done.
        val isUndone = written.trim() == body.trim() && drafted.trim() != body.trim()

        val isKept =
            written.isNotEmpty() &&
                !isUndone &&
                BackedFigures.missingIn(text = written, sources = listOf(body)).isEmpty() &&
                RewriteKept.isKept(written = written, body = body) &&
                KeptSentences.lostIn(written = written, body = body).isEmpty()

        if (!isKept) throw ComposeProblem(problem = ActionProblem.NotKept)

        return step.copy(
            dropped = BackedFigures.missingIn(text = body, sources = listOf(written)),
            line = now,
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

    // A part's text written again, and once more when it left sentences out, named this time: Café con leche made a
    // recipe lost "Mornings in Lisbon taste like this too." and was refused (held-out 16, 2026-12-11).
    private suspend fun keptOf(text: String, what: String, place: Pair<Int, Int>?): String {
        val first = rewrittenOf(text = text, what = what, place = place)

        val lost = KeptSentences.lostIn(written = first, body = text)
        if (lost.isEmpty()) return first

        val second = rewrittenOf(text = text, what = what, place = place, lost = lost)

        // Left out again, the rest of the note is not written: the rewrite is refused.
        if (KeptSentences.lostIn(written = second, body = text).isNotEmpty()) {
            throw ComposeProblem(problem = ActionProblem.NotKept)
        }

        return second
    }

    // A part's text written again; [place] is its number and the parts' count when the note has several. A part that
    // is a code block keeps its fence.
    private suspend fun rewrittenOf(
        text: String,
        what: String,
        place: Pair<Int, Int>?,
        lost: List<String> = emptyList()
    ): String {
        val reply = ReplyText.of(
            llmEngine = llmEngine,
            messages = RewritePrompt.messages(text = text, what = what, place = place, lost = lost),
            options = GenerationOptions(
                maxTokens = llmEngine.countTokens(text = text) * GROWTH + MORE_TOKENS,
                temperature = 0f
            )
        )

        val isFenced = RewriteKept.unwrapped(text = text) != text.trim()
        return if (isFenced) reply.trim() else RewriteKept.unwrapped(text = reply)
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
