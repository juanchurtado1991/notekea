package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.actions.TaskMatch
import app.notekea.feature.chat.domain.tools.CutList
import app.notekea.feature.chat.domain.tools.ToolContext

internal object ChangeChecks {
    private const val MOST_TASKS = 15
    private const val MOST_TRASHED = 10

    private val OBJECT = Regex("^\\{\\s*[\"']?[^\"'{}:]+[\"']?\\s*:\\s*(.*?)\\s*}$", RegexOption.DOT_MATCHES_ALL)

    private val WRAPPERS = listOf('{' to '}', '"' to '"', '\'' to '\'')
    private val WRAPPING = WRAPPERS.flatMap { listOf(it.first, it.second) } + ' '

    fun writtenOf(text: String): String {
        val inner = OBJECT
            .matchEntire(text.trim())
            ?.groupValues
            ?.get(index = 1) ?: text

        val written = unwrapped(inner.trim())
        return if (written.all { it in WRAPPING }) "" else written
    }

    // A single mark is the person's own (6", rock 'n'); only pairs around the whole text are removed.
    private tailrec fun unwrapped(text: String): String {
        val isWrapped = WRAPPERS.any { (open, close) ->
            text.length > 1 &&
                text.first() == open &&
                text.last() == close &&
                text.drop(1).dropLast(1).none { it == open || it == close }
        }

        return if (isWrapped) unwrapped(text.drop(1).dropLast(1).trim()) else text
    }

    fun said(problem: ActionProblem): String = when (problem) {
        is ActionProblem.Missing -> {
            "the ${problem.field.written} is missing"
        }

        is ActionProblem.UnknownNote -> {
            "no note is named \"${problem.name}\""
        }

        is ActionProblem.UnknownFolder -> {
            "no folder is named \"${problem.name}\""
        }

        is ActionProblem.SharedName -> {
            "${problem.paths.size} notes or folders are named \"${problem.name}\": " +
                "${problem.paths.joinToString()}; write the whole path of the one the task means"
        }

        is ActionProblem.PageUnread -> {
            "the page \"${problem.url}\" was not read in this turn: fetch it first, then write from it"
        }

        is ActionProblem.TooManyNotes -> {
            "it names ${problem.count} notes, more than the ${problem.most} one change takes"
        }

        is ActionProblem.Exists -> {
            "a note \"${nameOf(problem.path)}\" is already there"
        }

        is ActionProblem.UnknownTask -> {
            "no open task of the note reads \"${problem.text}\""
        }

        is ActionProblem.UnknownLine -> {
            "no one line of the note reads \"${problem.text}\""
        }

        else -> {
            "the vault cannot take it as written"
        }
    }

    fun chartNamed(problem: ActionProblem, kind: ActionKind, context: ToolContext): String? {
        val named = (problem as? ActionProblem.UnknownNote)?.name ?: return null

        if (kind !in TEXT_CHANGES) return null

        val name = nameKeyOf(ChartFile.withoutExtension(named.trim()))

        val charts = (context.notes.map { it.file.path } + context.charts)
            .filter { it.isChart }
            .distinct()

        val sameName = charts.filter { nameKeyOf(ChartFile.nameOf(it)) == name }

        val chart = charts.firstOrNull { nameKeyOf(ChartFile.withoutExtension(it.value)) == name }
            ?: sameName.singleOrNull()

        if (chart == null) {
            return sameName.takeIf { it.isNotEmpty() }?.let { shared ->
                "${shared.size} charts are named \"$named\": ${shared.joinToString { it.value }}. Ask the person " +
                    "which one with ask_user, unless the task says it. No note is changed."
            }
        }

        val folder = chart
            .parent
            ?.takeUnless { it.isRoot }
            ?.let { " and folder \"${it.value}\"" }
            .orEmpty()

        return "\"$named\" is a chart, not a note: a chart is changed by calling make_chart again with its " +
            "title \"${ChartFile.nameOf(chart)}\"$folder, the whole chart written with the change. No note is changed."
    }

    private val TEXT_CHANGES = setOf(
        ActionKind.APPEND_TEXT,
        ActionKind.ADD_TASK,
        ActionKind.COMPLETE_TASK,
        ActionKind.CHANGE_LINE,
        ActionKind.REMOVE_LINE,
        ActionKind.REWRITE_NOTE
    )

    fun notTemplate(step: PlannedStep, context: ToolContext, isAsked: Boolean): String? {
        val template = step[ActionField.TEMPLATE] ?: return null
        val isFine = isAsked || isTemplate(template, context)
        if (isFine) return null

        return "\"$template\" is no template: create_note copies a template into the new note. When the task says " +
            "what the note holds, call write_note with the notes it is written from; else call create_note " +
            "without a template."
    }

    fun isTemplate(name: String, context: ToolContext): Boolean = context
        .noteNamed(name = name)
        ?.let { context.isTemplate(it) } == true

    fun impossible(
        checked: ActionStep,
        before: List<ActionStep>,
        context: ToolContext
    ): Refusal? = when (checked.kind) {
        ActionKind.COMPLETE_TASK -> {
            unmatched(checked, before, context)
        }

        ActionKind.TRASH -> {
            manyTrashed(checked, before)
        }

        ActionKind.SET_PROPERTY -> {
            (FollowedValue.unasked(checked, context) ?: HeldAlready.unneeded(checked, before, context))
                ?.let { Refusal(it) }
        }

        ActionKind.ADD_TAG -> {
            HeldAlready.unneeded(checked, before, context)?.let { Refusal(it) }
        }

        else -> {
            PointedNote.unpointed(checked, before, context)?.let { Refusal(it) }
        }
    }

    // The limit counts earlier batches too, so a vault is not trashed in pieces.
    private fun manyTrashed(step: ActionStep, before: List<ActionStep>): Refusal? {
        val trashed = (before.filter { it.kind == ActionKind.TRASH } + step).sumOf { it.notes.size }
        if (trashed <= MOST_TRASHED) return null

        return Refusal(
            "a turn moves at most $MOST_TRASHED notes to the trash, and this is $trashed: none is trashed, the " +
                "ones proposed before taken out too. Answer that the chat trashes a few notes at a time, and that " +
                "many are trashed by selecting them in the file list and pressing Delete.",
            dropped = ActionKind.TRASH
        )
    }

    private fun unmatched(
        step: ActionStep,
        before: List<ActionStep>,
        context: ToolContext
    ): Refusal? {
        val note = step.notes.firstOrNull() ?: return null

        val tasks = TaskMatch.tasksOf(note, context.notes, before)
        val wanted = step.text.orEmpty()

        val open = tasks
            .filterNot {
                it.isDone || it.text.isBlank()
            }.map { "- ${TaskMatch.textOf(it)}" }
            .let { CutList.inLines(it, MOST_TASKS) }
            .ifEmpty { "(none)" }

        return when (val match = TaskMatch.of(tasks, wanted)) {
            is TaskMatch.One -> {
                null
            }

            is TaskMatch.Several -> {
                Refusal(
                    "${match.texts.size} open tasks of ${nameOf(note)} read like \"$wanted\":\n" +
                        match.texts.joinToString("\n") { "- $it" } +
                        "\nCall complete_task with the one the task means, or ask_user when it does not say."
                )
            }

            TaskMatch.None -> {
                Refusal(
                    "No open task of ${nameOf(note)} reads like \"$wanted\". Its open tasks:\n$open\n" +
                        "Call complete_task with one of them as written, or say the task is not there."
                )
            }
        }
    }

    fun corrected(step: PlannedStep, changes: List<PlannedStep>): PlannedStep? = changes.lastOrNull { earlier ->
        val isAlike = earlier.kind == step.kind && earlier.fields == step.fields
        val notes = namedOf(step)
        val others = namedOf(earlier)
        val isNested = notes.containsAll(others) || others.containsAll(notes)

        val isWrittenOver = earlier.kind == step.kind || step.kind == ActionKind.WRITE_FROM_NOTES

        val isSameNewNote =
            earlier.kind in ActionKind.ONE_NEW_FILE &&
                step.kind in ActionKind.ONE_NEW_FILE &&
                isWrittenOver &&
                NotePlace.of(earlier).isSame(NotePlace.of(step))

        // A change naming no note is the open note's and must never replace one naming it in a list.
        val isRenoted =
            isAlike &&
                isNested &&
                notes.isNotEmpty() &&
                others.isNotEmpty()

        isSameNewNote ||
            isRenoted ||
            isRewritten(earlier, step)
    }

    fun namedOf(step: PlannedStep): Set<String> = (step.notes + listOfNotNull(step[ActionField.NOTE])).toSet()

    private fun isRewritten(earlier: PlannedStep, step: PlannedStep): Boolean {
        val isSameKind = earlier.kind == step.kind

        val isSameNote = isSameNote(earlier[ActionField.NOTE], step[ActionField.NOTE])

        val isWrittenOver = when (step.kind) {
            ActionKind.APPEND_TEXT -> {
                AppendedText.holds(step, earlier) ||
                    AppendedText.isShortened(step, earlier) ||
                    AppendedText.isSectionAgain(step, earlier)
            }

            ActionKind.REWRITE_NOTE -> {
                true
            }

            else -> {
                false
            }
        }

        return isSameKind &&
            isSameNote &&
            isWrittenOver
    }

    fun isSameNote(one: String?, other: String?): Boolean =
        one != null && other != null && NotePlace.named(one).isSame(NotePlace.named(other))

    private fun nameOf(path: RelativePath): String = path.bare()
}
