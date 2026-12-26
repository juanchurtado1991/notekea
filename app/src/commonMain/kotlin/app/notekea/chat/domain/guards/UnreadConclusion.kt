package app.notekea.chat.domain.guards

import app.notekea.chat.domain.finish.TurnSources
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.app.FigureReason
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/** The unread note a conclusion names: "Suppliers" orders summed from a note never read. */
internal object UnreadConclusion {
    /**
     * The unread note [call] names first, its reason left aside, once each, unless quoted from a note read: only the
     * notes the call names are checked against the lines read, a vault's thousands are not.
     */
    fun noteOf(call: ToolCall, state: TurnState): RelativePath? {
        val written = call
            .arguments
            .filterKeys { it != FigureReason.WHY }
            .values
            .joinToString("\n")

        val read = state.turn.reads.read
        val readLines = readLinesOf(state)

        return state
            .turn
            .looked
            .map { it.file.path }
            .filter {
                it.isMarkdown &&
                    it !in read &&
                    it.nameWithoutExtension.length >= MIN_NAME &&
                    // A template holds blanks, no fact to conclude from: one named, unread, turns back no answer.
                    !state.turn.isTemplate(it)
            }.mapNotNull { path ->
                TurnSources
                    .namedAt(written, path.nameWithoutExtension)
                    ?.let {
                        path to it
                    }
            }.filterNot { (path, _) ->
                isQuoted(path.nameWithoutExtension, written, readLines)
            }.sortedBy { (_, at) -> at }
            .map { (path, _) -> path }
            .firstOrNull { state.told.add(Told.UNREAD_NAMED, it.value) }
    }

    // A name quoted from a note read: a line of it writes the name and a figure the call writes with it. So
    // "Deposits" rows, each linking a client, need no client read; a link of Home's, with no figure, leaves
    // "Suppliers" unread.
    private fun isQuoted(name: String, written: String, readLines: List<String>): Boolean {
        val figures = written
            .lines()
            .filter { isNamedIn(it, name) }
            .flatMap { FigureValues.allIn(it) }

        return readLines.any { line ->
            val isNamed = isNamedIn(line, name)

            isNamed &&
                FigureValues.allIn(text = line).any { value ->
                    figures.any { FigureValues.isSame(it, value) }
                }
        }
    }

    // Whether [line] names [name] as a whole word, its words looked for before the regex is made.
    private fun isNamedIn(line: String, name: String): Boolean {
        val isWritten = nameKeyOf(name) in nameKeyOf(line)
        return isWritten && TurnSources.namedAt(line, name) != null
    }

    // The lines the notes read so far gave, as the model was shown them, without those given of the notes on their
    // topic: a few lines of "Suppliers" are not the note, and a total, or "there is no other", may need the rest.
    private fun readLinesOf(state: TurnState): List<String> = state
        .found
        .filter { it.isOf(ReadTool.NAME) }
        .map { withoutParts(it.text, state.turn.reads.givenInPart) }
        .flatMap { it.lines() }

    private fun withoutParts(read: String, parts: List<String>): String =
        parts.fold(read) { text, part -> text.replace(part, "") }

    private const val MIN_NAME = 4
}
