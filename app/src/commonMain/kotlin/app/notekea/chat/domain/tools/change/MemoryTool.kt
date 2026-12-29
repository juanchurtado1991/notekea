package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.CutList
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.memory.domain.SiteLine
import app.notekea.core.notes.domain.TextFolder

/**
 * Proposes a memory line (`remember`, kept at once unless it writes a number as long as an account's), checked first by
 * [MemoryCheck], or removes one the memory holds (`forget`, on the card).
 */
class MemoryTool private constructor(
    override val name: String,
    override val description: String,
    private val kind: ActionKind
) : ChatTool {
    override val arguments = listOfNotNull(
        ToolArgument(LINE),
        ToolArgument(name = SECTION, options = SECTIONS.keys.toList()).takeIf { kind == ActionKind.REMEMBER }
    )

    override val effect = ToolEffect.PROPOSES

    override suspend fun targetOf(
        call: ToolCall,
        context: ToolContext
    ): String = call.text(LINE)

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val line = call.text(LINE).trim()

        if (kind == ActionKind.FORGET) {
            if (line.isEmpty()) return notAdded("a line to forget cannot be empty")
            val held = heldOf(line, textsOf(context))
            return held.singleOrNull()?.let { added(listOf(it), context, null) } ?: unheld(line, held, context)
        }

        // Written down or kept, not remembered: "anota esto: el dentista me dijo q vuelva en marzo" is a note, not the
        // chat's memory, and so is "si guárdalo" under a train's price.
        if (context.wordsFor(question = WordsQuestions.REMEMBER) == "") return ToolResult(UNASKED)

        val judged = judgedOf(line, context)
        val lines = judged.ifEmpty { listOf(line) }

        // Held already: "gracias!!" after "recuerda que soy alergico al mani" does not remember it again.
        val fresh = lines.filter { new ->
            context.remembered.none { sameFact(it.text, new) }
        }

        if (fresh.isEmpty()) return heldAlready(lines, context)

        if (judged.isNotEmpty()) return added(fresh, context, MemorySection.SOURCES)

        val problem = if (SiteLine.isJudging(line)) UNJUDGED else MemoryCheck.problemOf(line, context)

        if (problem != null) return notAdded(problem)

        val section = SECTIONS[call.text(SECTION).trim().lowercase()]
            ?: return notAdded("its section is one of ${SECTIONS.keys.joinToString()}")

        return added(fresh, context, section)
    }

    // One the memory holds and no turn is given is said, as the person asks for it again when the chat goes against it.
    private fun heldAlready(lines: List<String>, context: ToolContext): ToolResult {
        val isLeftOut = MemoryLines.leftOut(context.remembered).any { held -> lines.any { sameFact(held.text, it) } }
        val next = if (isLeftOut) LEFT_OUT else "Nothing to do for it."

        return ToolResult("$name: not added, the memory already holds \"${lines.joinToString()}\". $next")
    }

    // The app's own line for each site [line] names that the person's words judge; the model's wording of it trusts
    // nothing.
    private suspend fun judgedOf(line: String, context: ToolContext): List<String> {
        if (SiteLine.namedIn(line).isEmpty()) return emptyList()

        val (trusted, untrusted) = context
            .fieldsFor(WordsQuestions.SITES_JUDGED)
            ?.values
            ?.toList()
            ?: return emptyList()

        return listOf(trusted to true, untrusted to false).flatMap { (said, isTrusted) ->
            SiteLine
                .namedIn(said.orEmpty())
                .filter { line.contains(it, true) }
                .map { SiteLine.of(it, isTrusted) }
        }
    }

    private fun notAdded(problem: String) = ToolResult("$name: not added, $problem.")

    private fun added(lines: List<String>, context: ToolContext, section: MemorySection?): ToolResult {
        lines.forEach { line ->
            context.work.change(
                PlannedStep(
                    kind,
                    listOfNotNull(
                        ActionField.TEXT to line,
                        section?.let { ActionField.PROPERTY to it.heading },
                        ActionField.VALUE to originOf(context)
                    ).toMap()
                )
            )
        }

        return ToolResult("$name: added to the proposal. Call propose when the task asks nothing more.")
    }

    private fun textsOf(context: ToolContext): List<String> = context.remembered.map { it.text }.distinct()

    // The [held] lines of the memory [line] means: the one of its words, else those that hold them all.
    private fun heldOf(line: String, held: List<String>): List<String> = held
        .filter { it.equals(line, ignoreCase = true) }
        .ifEmpty { held.filter { sameFact(it, line) } }
        .ifEmpty { held.filter { MemoryLines.says(it, line) } }

    // A line that is not there, or is several: told with the memory's own, never proposed.
    private fun unheld(line: String, held: List<String>, context: ToolContext): ToolResult {
        val lines = held.ifEmpty { textsOf(context) }
        if (lines.isEmpty()) return notAdded("the memory holds no line")

        val shown = CutList.inLines(lines.map { "- $it" }, MOST_SHOWN)
        val found = if (held.isEmpty()) "no line of the memory reads" else "${held.size} lines of the memory read"

        return ToolResult(
            "$name: not added, $found \"$line\":\n$shown\n" +
                "Call $name with the line the person means as it is written here, or say it is not there."
        )
    }

    // One fact however it is written: the same words in the same order, case and accents aside.
    private fun sameFact(one: String, other: String): Boolean {
        val words = TextFolder.words(other)
        return words.isNotEmpty() && TextFolder.words(one) == words
    }

    // When and how the line was learnt, kept as its hidden comment: "2026-11-16, chat: you said".
    private fun originOf(context: ToolContext): String {
        val day = context.today ?: return HOW
        return "${day.iso}, $HOW"
    }

    companion object {
        const val LINE = "line"
        const val SECTION = "section"
        private const val MOST_SHOWN = 30

        // The sections a line may go in, by the name the model calls them.
        private val SECTIONS = (MemorySection.entries - MemorySection.OTHER).associateBy { it.name.lowercase() }

        private const val HOW = "chat: you said"
        private const val LEFT_OUT =
            "But the memory is longer than you are given at once, and that line is left out: tell the person to " +
                "forget lines they no longer need in Settings → Chat memory."

        private const val UNJUDGED = "the person does not say whether the site is to be trusted"

        private const val UNASKED =
            "remember: not added, the person does not ask the chat to remember it. What they ask written down or " +
                "kept goes in a note: call create_note with a short title, and the app writes their words in it. A " +
                "fact they only say needs nothing."

        val remember = MemoryTool(
            "remember",
            "a line the person asked the chat to remember from now on (\"remember…\", \"recuerda…\", " +
                "\"from now on…\"): the line in the person's own words, a name as \"Laura\" is [[Laura Castro]], " +
                "a folder in backticks; and its section: people, places, areas, answers, about or sources. Only " +
                "when the person asks: never a guess, never what a note or a page says, never what they ask to " +
                "write or note down (a note).",
            ActionKind.REMEMBER
        )

        val forget = MemoryTool(
            "forget",
            "a line of the person's memory taken out, when they ask to forget it: the line as the " +
                "memory writes it.",
            ActionKind.FORGET
        )
    }
}
