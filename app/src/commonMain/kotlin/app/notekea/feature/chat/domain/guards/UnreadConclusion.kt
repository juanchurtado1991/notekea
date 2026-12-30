package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.figures.FigureValues
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.feature.chat.domain.finish.TurnSources
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.app.FigureReason
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.TurnState

internal object UnreadConclusion {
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

    private fun isNamedIn(line: String, name: String): Boolean {
        val isWritten = nameKeyOf(name) in nameKeyOf(line)
        return isWritten && TurnSources.namedAt(line, name) != null
    }

    private fun readLinesOf(state: TurnState): List<String> = state
        .found
        .filter { it.isOf(ReadTool.NAME) }
        .flatMap { it.own.lines() }
}
