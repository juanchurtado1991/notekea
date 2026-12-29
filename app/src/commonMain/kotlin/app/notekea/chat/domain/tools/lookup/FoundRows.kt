package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.actions.NearbyNotes
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.app.DatePhrases
import app.notekea.core.domain.Outcome

/**
 * The notes or tasks a finding step lists, as a tool's result, a line each; [of]'s `keep` filters the rows, `noneKept`
 * lists all when it keeps none, and `leftOut` counts those left out.
 */
internal class FoundRows(private val actionRunner: ActionRunner) {
    suspend fun of(
        step: ActionStep,
        context: ToolContext,
        keep: (FoundRow) -> Boolean = { true },
        noneKept: String? = null,
        leftOut: ((List<FoundRow>) -> String)? = null
    ): ToolResult {
        val isBrokenLinks = step.kind == ActionKind.LIST_BROKEN_LINKS

        // A link is broken by what the whole vault has: from a folder alone, every link out of it would be.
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

        // The query it ran, so the next call can try other words when a tag or a property was guessed wrong.
        if (rows.isEmpty()) {
            val query = found.query?.let { " with the query:\n$it" }.orEmpty()
            val nearby = found.nearby?.let { nearbyOf(it) }.orEmpty()

            // Given notes to go on with, it did not come back empty-handed.
            return ToolResult(
                "${askedOf(step)}: nothing found$query.$nearby",
                found.nearby?.notes.isNullOrEmpty()
            )
        }

        // What the range left out, counted: two late tasks alone are not taken for all 18 open.
        val outside = (found.rows - rows.toSet())
            .takeIf { it.isNotEmpty() }
            ?.let { leftOut?.invoke(it) }
            ?.let { "\n$it" }
            .orEmpty()

        return ToolResult(
            "$lead${askedOf(step)}:\n${linesOf(rows)}$outside"
        )
    }

    // Why it found nothing, when its folder or tag chose some notes: "socios con status activo" finds none, as no
    // socio's note has status. Those notes are given as what they are, not in the turn's tables, which prove that a
    // row matches: told only to ask otherwise, the model made up another filter, then asked the person for one.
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

        // Said, so 30 rows are not taken for all of them.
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

    // The result's heading, as every tool's: its name, and in quotes what it was asked.
    private fun askedOf(step: ActionStep): String = step.kind.written + step.request?.let { " \"$it\"" }.orEmpty()

    // Why it found nothing, and where else to look: "nothing found" alone had the 9B ask for "notes tagged idea"
    // three times (the loop's fifth run). A query only chooses by properties.
    private fun failedOf(step: ActionStep, problem: ActionProblem): String {
        val why = when (problem) {
            is ActionProblem.UnknownQuery -> {
                problem.property?.let { "no property \"$it\" in the vault" }
                    ?: "it is not a choice by properties"
            }

            is ActionProblem.UnknownTag -> {
                "no note has the tag \"${problem.tag}\""
            }

            else -> {
                "it could not be run"
            }
        }

        val elsewhere = if (step.kind == ActionKind.FIND_NOTES) " $ELSEWHERE" else ""

        return "${askedOf(step)}: nothing found, as $why.$elsewhere"
    }

    // "(later, due 2027-01-15 (Friday))": the Tasks tab's group and the day the task writes.
    private fun whenOf(row: FoundRow): String {
        val parts = listOfNotNull(
            row.due,
            row.date?.let { "due ${DatePhrases.written(it)}" }
        )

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
