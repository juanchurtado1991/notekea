package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.plan.WrittenDown
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolArgument
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.ToolResult
import app.notekea.core.memory.domain.MemoryCheck
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.RelativePath

/**
 * A line of the chat's memory proposed (`remember`, kept at once by the chat) or taken out (`forget`, on the
 * card like every change; `docs/agent-memory.md`, "How a line is written"). A line to remember is checked first
 * with no model call ([MemoryCheck]): only what the person said, one short fact, nothing secret or guessed.
 */
class MemoryTool private constructor(
    override val name: String,
    override val description: String,
    private val kind: ActionKind
) : ChatTool {
    override val arguments = listOfNotNull(
        ToolArgument(name = LINE),
        ToolArgument(name = SECTION).takeIf { kind == ActionKind.REMEMBER }
    )

    override val effect = ToolEffect.PROPOSES

    override fun targetOf(call: ToolCall, context: ToolContext): String = call.text(name = LINE)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val line = call.text(name = LINE).trim()
        val section = sectionOf(written = call.text(name = SECTION))

        // Written down, not remembered: "anota esto: el dentista me dijo q vuelva en marzo" went to the chat's
        // memory, and no note was made (suite3 3, 2026-12-11).
        val asking = WrittenDown.askingOf(task = context.task)

        val isWrittenDown =
            kind == ActionKind.REMEMBER &&
                asking != null &&
                !isRememberAsked(task = context.task, asking = asking)

        // An answer to keep is a note: "si guárdalo" under a train's price tried the memory four times, and nothing was
        // kept (held-out web 3, 2026-12-15).
        val said = PastedText.wordsOf(request = context.task)

        val isAnswerKept =
            kind == ActionKind.REMEMBER &&
                PastedText.KEPT in context.task &&
                !isRememberAsked(task = context.task, asking = said)

        if (isWrittenDown || isAnswerKept) return ToolResult(forModel = WRITE_IT)

        // Held already: "gracias!!" after "recuerda que soy alergico al mani" remembered it again (held-out 17,
        // 4-bit batch 17e, 2026-12-12).
        val held = context.remembered.firstOrNull { sameFact(one = it, other = line) }

        if (kind == ActionKind.REMEMBER && held != null) {
            return ToolResult(forModel = "$name: not added, the memory already holds \"$held\". Nothing to do for it.")
        }

        val problem = if (kind == ActionKind.REMEMBER) {
            MemoryCheck.problemOf(
                line = line,
                said = context.task,
                notes = context.notes.map { it.file.path.bare() },
                folders = context.notes.mapNotNull { it.file.path.parent?.value }.distinct()
            )
        } else {
            "a line to forget cannot be empty".takeIf { line.isEmpty() }
        }

        if (problem != null) return ToolResult(forModel = "$name: not added, $problem.")

        context.work.change(
            step = PlannedStep(
                kind = kind,
                fields = mapOf(
                    ActionField.TEXT to line,
                    ActionField.PROPERTY to section.heading,
                    ActionField.VALUE to originOf(context = context)
                )
            )
        )

        return ToolResult(forModel = "$name: added to the proposal. Call propose when the task asks nothing more.")
    }

    // One fact however it is written: the same words, case and accents aside.
    private fun sameFact(one: String, other: String): Boolean {
        val words = MemoryLines.wordsOf(text = other).toSet()
        return words.isNotEmpty() && MemoryLines.wordsOf(text = one).toSet() == words
    }

    // When and how the line was learnt, kept as its hidden comment: "2026-11-16, chat: you said".
    private fun originOf(context: ToolContext): String {
        val day = context.today ?: return HOW
        return "${day.iso}, $HOW"
    }

    // The section the model names, by a word of its heading; People and names when it names none.
    private fun sectionOf(written: String): MemorySection {
        val word = written.trim().lowercase()

        return MemorySection
            .entries
            .filter { it != MemorySection.OTHER }
            .firstOrNull {
                word.isNotEmpty() && (it.name.lowercase() == word || word in it.heading.lowercase())
            } ?: MemorySection.PEOPLE
    }

    companion object {
        const val LINE = "line"
        const val SECTION = "section"
        private const val HOW = "chat: you said"

        // Remembering asked in the asking words, or after the text as a sentence or a clause of its own: "anota esto:
        // vuelvo en marzo, y recuerda que prefiero notas cortas", "… en marzo. Recuérdalo."
        private fun isRememberAsked(task: String, asking: String): Boolean {
            val words = PastedText.wordsOf(request = task)

            val isJoined = Regex(
                pattern = "(\\b(y|and|also|también),?|[.!?]) +${REMEMBER_ASKED.pattern}",
                option = RegexOption.IGNORE_CASE
            )
                .containsMatchIn(input = words)

            return isJoined || REMEMBER_ASKED.containsMatchIn(input = asking)
        }

        // Asked remembered as well: "anota esto: …, y recuerda que prefiero notas cortas" keeps its memory line.
        private val REMEMBER_ASKED = Regex(
            pattern = "\\b(remember|recuerda|recuérdalo|acuérdate|don't forget|no olvides|keep in mind|ten en cuenta|" +
                "memoriza|from now on|de ahora en adelante)" +
                "(?![\\p{L}\\p{N}])",
            option = RegexOption.IGNORE_CASE
        )

        private const val WRITE_IT =
            "remember: not added, the person asks for it written down in a note, not remembered. " +
                "Call create_note " +
                "with a short title: the app writes their words in it."

        val remember = MemoryTool(
            name = "remember",
            description = "a line the person asked the chat to remember from now on (\"remember…\", \"recuerda…\", " +
                "\"from now on…\"): the line in the person's own words, a name as \"Laura\" is [[Laura Castro]], " +
                "a folder in backticks; and its section: people, places, areas, answers, about or sources. Only " +
                "when the person asks: never a guess, never what a note or a page says, never what they ask to " +
                "write or note down (a note).",
            kind = ActionKind.REMEMBER
        )

        val forget = MemoryTool(
            name = "forget",
            description = "a line of the person's memory taken out, when they ask to forget it: the line as the " +
                "memory writes it.",
            kind = ActionKind.FORGET
        )
    }
}
