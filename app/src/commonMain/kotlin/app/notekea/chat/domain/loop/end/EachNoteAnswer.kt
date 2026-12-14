package app.notekea.chat.domain.loop.end

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.checks.NoteNames
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameQuestions
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.NoteProperties
import app.notekea.chat.domain.prompt.AnswerLinks
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.EachNotePrompt
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tool.ModelJson
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.NoteEntry

/**
 * The answer about each of the notes a condition picks out ("summarize my October meetings"), written note by note:
 * each part from its own note's text alone, put together by the code under the note's name. Written in one go, the 12B
 * credited a budget's table to the kickoff and left the design review's decisions out (the fresh batch's 20, 18r).
 */
internal class EachNoteAnswer(
    private val llmEngine: LlmEngine,
    modelJson: ModelJson,
    private val vaultGuide: VaultGuide
) {
    private val asking = FrameQuestions(llmEngine = llmEngine, modelJson = modelJson)

    /**
     * The answer of [state]'s task, note by note, from the notes read that its [conclusion] names, shown as it is
     * written ([onText]); null when the task is not about each of several notes, and the answer is written in one go.
     */
    suspend fun writtenOf(
        state: TurnState,
        conclusion: String,
        onText: suspend (String) -> Unit
    ): String? {
        val isEvery = state.frame?.count == FrameCount.EVERY
        val isQuestion = (state.kind ?: WorkKind.ASK) == WorkKind.ASK
        if (!isEvery || !isQuestion) return null

        // A conclusion that the notes lack it is no summary of them.
        if (AnswerPrompt.isNotFoundReply(text = conclusion)) return null
        val notes = notesOf(state = state, conclusion = conclusion) ?: return null
        if (asking.isEachOf(task = state.task) != true) return null

        val texts = vaultGuide.textsOf(vaultPath = state.turn.vaultPath, notes = notes)
        val parts = mutableListOf<String>()

        notes.forEach { note ->
            val text = NoteProperties.of(note = note).joinToString(separator = "") { "$it\n" } +
                texts[note.file.path].orEmpty()

            val said = saidOf(
                task = state.task,
                name = note.file.path.bare(),
                text = text,
                language = state.context.language
            ) ?: return null

            if (!isNone(said = said)) {
                val kept = AnswerLinks.kept(answer = said, known = "$text\n${state.task}")
                parts += "- **${note.file.path.bare().substringAfterLast(delimiter = '/')}**: $kept"
                onText(parts.joinToString(separator = "\n"))
            }
        }

        return parts.takeIf { it.size >= MIN_NOTES }?.joinToString(separator = "\n")
    }

    // The notes read that the conclusion names by their words, of the folder most of them are in: the meetings, not
    // the project a meeting links to, nor the daily notes read on their days. Two at least, and no more than are
    // written one by one; two folders as many leave it to the answer in one go.
    private fun notesOf(state: TurnState, conclusion: String): List<NoteEntry>? {
        val read = state.turn.reads.read.toSet()

        val named = state.turn.notes.filter { note ->
            val path = note.file.path

            path in read &&
                path.isMarkdown &&
                NoteNames.isWorded(path = path) &&
                NoteNames.isNamed(path = path, answer = conclusion)
        }

        val counts = named
            .groupingBy { it.file.path.parent }
            .eachCount()
            .entries
            .sortedByDescending { it.value }

        val isTied = counts.size > 1 && counts[0].value == counts[1].value
        if (isTied) return null
        val folder = counts.firstOrNull()?.key

        return named
            .filter { it.file.path.parent == folder }
            .sortedBy { it.file.path.value }
            .takeIf {
                it.size in MIN_NOTES..MOST_NOTES
            }
    }

    // What one note says of the task, or NONE; null when the model fails, and the answer is written in one go.
    private suspend fun saidOf(
        task: String,
        name: String,
        text: String,
        language: String?
    ): String? = try {
        ReplyText
            .of(
                llmEngine = llmEngine,
                messages = EachNotePrompt.note(
                    task = task,
                    name = name,
                    text = text.take(n = MOST_READ),
                    language = language
                ),
                options = GenerationOptions(maxTokens = NOTE_TOKENS, temperature = 0f)
            )
            .trim()
            .takeIf { it.isNotEmpty() }
    } catch (_: LlmException) {
        null
    }

    // "NONE", as the model may write it: "NONE.", "**NONE**".
    private fun isNone(said: String): Boolean =
        said.filter { it.isLetter() }.equals(other = EachNotePrompt.NONE, ignoreCase = true)

    private companion object {
        const val MIN_NOTES = 2
        const val MOST_NOTES = 8
        const val MOST_READ = 4_000
        const val NOTE_TOKENS = 200
    }
}
