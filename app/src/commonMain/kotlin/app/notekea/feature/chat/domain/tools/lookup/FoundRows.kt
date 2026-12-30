package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.common.Outcome
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.actions.NearbyNotes
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.app.DatePhrases

internal class FoundRows(private val actionRunner: ActionRunner) {
    suspend fun of(
        step: ActionStep,
        context: ToolContext,
        keep: (FoundRow) -> Boolean = { true },
        noneKept: String? = null,
        leftOut: ((List<FoundRow>) -> String)? = null
    ): ToolResult {
        val isBrokenLinks = step.kind == ActionKind.LIST_BROKEN_LINKS

        val notes = if (isBrokenLinks) context.notes else context.looked

        val found = when (
            val result = actionRunner.find(context.vaultPath, step, notes)
        ) {
            is Outcome.Success -> if (isBrokenLinks) lookedOf(result.value, context) else result.value
            is Outcome.Failure -> return ToolResult(failedOf(step, result.error), true)
        }

        val kept = found.rows.filter(keep)

        val isWidened =
            kept.isEmpty() &&
                found.rows.isNotEmpty() &&
                noneKept != null

        val rows = if (isWidened) found.rows else kept
        val lead = if (isWidened) "$noneKept\n" else ""
        if (rows.isNotEmpty()) context.tables += found.copy(rows = rows)
        context.listed += kept.map { it.note }.toSet()

        if (rows.isEmpty()) {
            val query = found.query?.let { " with the query:\n$it" }.orEmpty()
            val nearby = found.nearby?.let { nearbyOf(it) }.orEmpty()

            return ToolResult("${askedOf(step)}: nothing found$query.$nearby", found.nearby?.notes.isNullOrEmpty())
        }

        val outside = (found.rows - rows.toSet())
            .takeIf { it.isNotEmpty() }
            ?.let { leftOut?.invoke(it) }
            ?.let { "\n$it" }
            .orEmpty()

        return ToolResult("$lead${askedOf(step)}:\n${linesOf(rows)}$outside")
    }

    // Nearby notes are not put in the turn's tables, which prove that a row matches.
    private fun nearbyOf(nearby: NearbyNotes): String {
        val lacking = nearby.lacking.joinToString()

        val why = if (lacking.isEmpty()) {
            ""
        } else {
            "\nNone of the notes it looked in has a value for $lacking, so nothing says which of them match."
        }

        val notes = nearby
            .notes
            .takeIf { it.isNotEmpty() }
            ?.let { "\nThese are the notes NOT filtered by $lacking:\n${linesOf(it.map { note -> FoundRow(note) })}" }
            .orEmpty()

        val properties = nearby
            .properties
            .takeIf { it.isNotEmpty() }
            ?.let { "\nThe notes it looked in have these properties: ${it.joinToString()}." }
            .orEmpty()

        return why + notes + properties
    }

    private fun linesOf(rows: List<FoundRow>): String {
        val lines = rows
            .take(n = ROWS)
            .joinToString("\n") {
                "- \"${it.note.bare()}\" ${cellsOf(it.cells)}" +
                    whenOf(it)
            }

        val more = (rows.size - ROWS)
            .takeIf { it > 0 }
            ?.let { "\n($it more, ${rows.size} in all: narrow the request to see them.)" }
            .orEmpty()

        return lines + more
    }

    private fun lookedOf(found: FoundNotes, context: ToolContext): FoundNotes {
        val looked = context.looked.mapTo(HashSet()) { it.file.path }
        return found.copy(rows = found.rows.filter { it.note in looked })
    }

    private fun askedOf(step: ActionStep): String = step.kind.written + step.request?.let { " \"$it\"" }.orEmpty()

    private fun failedOf(step: ActionStep, problem: ActionProblem): String {
        val why = when (problem) {
            is ActionProblem.UnknownQuery -> {
                problem.property?.let { "no property \"$it\" in the vault" }
                    ?: "it is not a choice by properties"
            }

            else -> {
                "it could not be run"
            }
        }

        val elsewhere = if (step.kind == ActionKind.FIND_NOTES) " $ELSEWHERE" else ""

        return "${askedOf(step)}: nothing found, as $why.$elsewhere"
    }

    private fun whenOf(row: FoundRow): String {
        val parts = listOfNotNull(row.due, row.date?.let { "due ${DatePhrases.written(it)}" })

        return if (parts.isEmpty()) "" else " (${parts.joinToString()})"
    }

    private fun cellsOf(row: List<String>): String = row
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    companion object {
        private const val ROWS = 30
        const val ELSEWHERE =
            "A tag is listed with list and its tag; words in the text with search; links with links; open tasks " +
                "with list, which shows each note's."
    }
}
