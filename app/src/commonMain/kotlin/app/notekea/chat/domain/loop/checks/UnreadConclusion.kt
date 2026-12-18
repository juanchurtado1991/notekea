package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.end.TurnSources
import app.notekea.chat.domain.loop.steps.ReadFirst
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.app.CalculateTool
import app.notekea.chat.domain.tool.app.DaysTool
import app.notekea.chat.domain.tool.app.FigureReason
import app.notekea.chat.domain.tool.app.TallyTool
import app.notekea.chat.domain.tool.change.ChangeChecks
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.notes.domain.RelativePath

/**
 * A conclusion drawn from text not read whole: a note the call names, unread ("Suppliers" orders summed from a note
 * never read), or search results alone. Told to read, a model answers unread; so the loop reads the note itself,
 * each once, and the model changes what it changes.
 */
internal object UnreadConclusion {
    /** The read the loop makes before [call]: the first unread note it names, else the search's first, else null. */
    fun readOf(call: ToolCall, state: TurnState): ReadFirst? {
        val reader = state.tools[ReadTool.NAME]
        if (reader == null || call.name !in CONCLUDING) return null

        val named = namedOf(call = call, state = state)

        val note = named ?: searchedOf(state = state) ?: return null

        val why = if (named != null) {
            "names ${note.bare()}, which you had not read"
        } else {
            "came from search results, which show only part of a note"
        }

        // Told to work it out again, the 12B wrote its right answer anew and lost a meeting it held (suite3 9,
        // 2026-12-17): what the note read changes is changed, the rest kept. The prompt holds what was found, never
        // the model's own calls, so the call held is given back: told to keep an answer it was not shown, the 12B
        // wrote another and lost the Retro October again (suite3 31, run qual3, 2026-12-18).
        return ReadFirst(
            call = ToolCall(
                name = ReadTool.NAME,
                arguments = mapOf(ReadTool.NOTE to note.bare())
            ),
            tool = reader,
            told = "(Not done: ${call.name} $why. ${note.bare()} is read above, whole. Your ${call.name} " +
                "was:\n${writtenOf(call = call)}\nIn it, change only what ${note.bare()} changes and keep the " +
                "rest as you wrote it.)"
        )
    }

    // What [call] writes, its reason left aside.
    private fun writtenOf(call: ToolCall): String = call
        .arguments
        .filterKeys { it != FigureReason.WHY }
        .values
        .joinToString(separator = "\n")

    // The unread note the call names first, its reason left aside, told once each, unless quoted from a note read:
    // only the notes the call names are checked against the lines read, a vault's thousands are not.
    private fun namedOf(call: ToolCall, state: TurnState): RelativePath? {
        val written = writtenOf(call = call)

        val read = state.turn.reads.read
        val readLines = readLinesOf(state = state)

        return state
            .turn
            .looked
            .map { it.file.path }
            .filter {
                it.isMarkdown &&
                    it !in read &&
                    it.nameWithoutExtension.length >= MIN_NAME &&
                    // A template holds blanks, no fact to conclude from: "the Budget meeting note" named
                    // Templates/Meeting, unread, and a right answer was turned back (suite3 40 on 18h).
                    !state.turn.isTemplate(path = it)
            }
            .mapNotNull { path ->
                TurnSources
                    .namedAt(written, path.nameWithoutExtension)
                    ?.let {
                        path to it
                    }
            }
            .filterNot { (path, _) ->
                isQuoted(name = path.nameWithoutExtension, written = written, readLines = readLines)
            }
            .sortedBy { (_, at) -> at }
            .map { (path, _) -> path }
            .firstOrNull { state.told.add(element = "$NAMED $it") }
    }

    // A name quoted from a note read: a line of it writes the name and a figure the call writes with it. So
    // "Deposits" rows, each linking a client, need no client read; a link of Home's, with no figure, leaves
    // "Suppliers" unread.
    private fun isQuoted(name: String, written: String, readLines: List<String>): Boolean {
        val figures = written
            .lines()
            .filter { isNamedIn(line = it, name = name) }
            .flatMap { FigureValues.allIn(text = it) }

        return readLines.any { line ->
            val isNamed = isNamedIn(line = line, name = name)

            isNamed &&
                FigureValues.allIn(text = line).any { value ->
                    figures.any { FigureValues.isSame(one = it, other = value) }
                }
        }
    }

    // Whether [line] names [name] as a whole word, its words looked for before the regex is made.
    private fun isNamedIn(line: String, name: String): Boolean {
        val isWritten = line.contains(other = name, ignoreCase = true)
        return isWritten && TurnSources.namedAt(line, name) != null
    }

    // The lines the notes read so far gave, as the model was shown them.
    private fun readLinesOf(state: TurnState): List<String> = state
        .foundAt
        .filterKeys { it.startsWith(prefix = "${ReadTool.NAME}:") }
        .values
        .mapNotNull { state.found.getOrNull(index = it) }
        .flatMap { it.lines() }

    // With nothing read, the first note the search showed, once.
    private fun searchedOf(state: TurnState): RelativePath? {
        val shown = state.turn.passages.firstOrNull()?.note

        val isFirst =
            shown != null &&
                state.turn.reads.read.isEmpty() &&
                state.told.add(element = SEARCHED)

        return shown?.takeIf { isFirst }
    }

    // The calls that conclude from the text found: the answer, and the figures worked out from it.
    private val CONCLUDING =
        setOf(AnswerTool.NAME, TallyTool.NAME, DaysTool.NAME, CalculateTool.NAME)

    private const val MIN_NAME = 4
    private const val NAMED = "unread named"
    private const val SEARCHED = "searched unread"
}
