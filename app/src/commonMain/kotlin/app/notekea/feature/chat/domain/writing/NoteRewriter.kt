package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.figures.BackedFigures
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.text.NoteParts
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.context.ModelProfile
import app.notekea.feature.chat.domain.prompt.RewritePrompt

/** The old text is kept in [ActionStep.line] so Do it sees whether the note changed since. */
internal class NoteRewriter(private val llmEngine: LlmEngine, private val noteTextCache: NoteTextCache) {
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
                    step.text.orEmpty(),
                    place
                )

                val isWhole = place == null || rewritten.length * SHORTEST_SHARE >= part.trim().length

                if (!isWhole) throw ComposeProblem(ActionProblem.NotKept)
                rewritten
            }.joinToString(PARAGRAPH)

        // Lines that were only links or tags are put back, as the model drops them.
        val written = RewriteKept.restored(RewriteKept.boxed(drafted, body), body)

        val isUndone = written.trim() == body.trim() && drafted.trim() != body.trim()

        val isKept =
            written.isNotEmpty() &&
                !isUndone &&
                BackedFigures.missingIn(written, listOf(body)).isEmpty() &&
                RewriteKept.isKept(written, body)

        if (!isKept) throw ComposeProblem(ActionProblem.NotKept)

        return step.copy(
            dropped = BackedFigures.missingIn(body, listOf(written)),
            gone = GoneLines.of(written, body),
            fewerLines = GoneLines.fewerIn(written, body),
            isReplaced = GoneLines.isReplaced(written, body),
            line = body,
            content = listOf(NoteDraft(path, written + "\n"))
        )
    }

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

    private suspend fun keptOf(text: String, what: String, place: Pair<Int, Int>?): String {
        val first = rewrittenOf(text, what, place)

        val lost = KeptSentences.lostIn(first, text)
        return if (lost.isEmpty()) first else rewrittenOf(text, what, place, lost)
    }

    private suspend fun rewrittenOf(
        text: String,
        what: String,
        place: Pair<Int, Int>?,
        lost: List<String> = emptyList()
    ): String {
        val reply = ReplyText.of(
            llmEngine,
            RewritePrompt.messages(text, what, place, lost),
            GenerationOptions(llmEngine.countTokens(text = text) * GROWTH + MORE_TOKENS, 0f)
        )

        val isFenced = RewriteKept.unwrapped(text = text) != text.trim()
        return if (isFenced) reply.trim() else RewriteKept.unwrapped(reply)
    }

    private companion object {
        const val GROWTH = 2
        const val MORE_TOKENS = 200

        const val ROOM_SHARE = 4
        const val PARAGRAPH = "\n\n"

        const val SHORTEST_SHARE = 2
    }
}
