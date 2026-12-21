package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath

/**
 * What a change tool checks of a call beyond the plan's own check: a value as written,
 * a refusal said in words, a change the vault cannot take answered before the card and not at Do it, and a change
 * that corrects one already added.
 */
internal object ChangeChecks {
    private const val MOST_TASKS = 15
    private const val MOST_TRASHED = 10
    private const val WRITTEN_ALREADY = "The proposal writes this note already. Call propose."

    // `{"value": 2}`, `{ "priority" : "high" }`: an object around the value a broken call wrote.
    private val OBJECT = Regex(
        pattern = "^\\{\\s*[\"']?[^\"'{}:]+[\"']?\\s*:\\s*(.*?)\\s*}$",
        option = RegexOption.DOT_MATCHES_ALL
    )

    /**
     * A tag, a property or a value as written, without the braces and quotes of a call that broke ("{2}", "}"); an
     * object-shaped one is its value first, as trimming its braces left `value": 2` (E1).
     */
    fun writtenOf(text: String): String {
        val inner = OBJECT
            .matchEntire(input = text.trim())
            ?.groupValues
            ?.get(index = 1) ?: text

        return inner.trim('{', '}', '"', '\'', ' ')
    }

    /** Why a step is not added, in words that name what is wrong, not a data class's text (E3). */
    fun said(problem: ActionProblem, call: ToolCall): String = when (problem) {
        is ActionProblem.Missing -> {
            val field = problem.field.written

            val written = call.arguments[field]?.trim().orEmpty()

            if (written.isEmpty()) {
                "the $field is missing"
            } else {
                "the $field \"$written\" says no $field"
            }
        }

        is ActionProblem.UnknownNote -> "no note is named \"${problem.name}\""

        is ActionProblem.UnknownFolder -> "no folder is named \"${problem.name}\""

        is ActionProblem.SharedName ->
            "${problem.paths.size} notes or folders are named \"${problem.name}\": " +
                "${problem.paths.joinToString()}; write the whole path of the one the task means"

        is ActionProblem.PageUnread ->
            "the page \"${problem.url}\" was not read in this turn: fetch it first, then write from it"

        is ActionProblem.TooManyNotes ->
            "it names ${problem.count} notes, more than the ${problem.most} one change takes"

        is ActionProblem.Exists -> "a note \"${nameOf(path = problem.path)}\" is already there"

        is ActionProblem.UnknownTask -> "no open task of the note reads \"${problem.text}\""

        is ActionProblem.UnknownLine -> "no one line of the note reads \"${problem.text}\""

        else -> "the vault cannot take it as written"
    }

    /**
     * A change of a note that names a chart: a chart's step is added by drawing it again, or the step went into the
     * note the chart was drawn from ("agrégale al gráfico un paso" would append to the recipe).
     */
    fun chartNamed(problem: ActionProblem, kind: ActionKind, context: ToolContext): String? {
        val named = (problem as? ActionProblem.UnknownNote)?.name ?: return null

        // Only a change of a note's text: a chart is moved, renamed, linked or trashed as a file.
        if (kind !in TEXT_CHANGES) return null

        val name = named.trim().removeSuffix(suffix = ChartFile.EXTENSION).lowercase()

        val chart = (context.notes.map { it.file.path } + context.charts)
            .filter { it.isChart }
            .firstOrNull {
                name == bareOf(chart = it).lowercase() || name == titleOf(chart = it).lowercase()
            }
            ?: return null

        val folder = chart
            .parent
            ?.takeUnless { it.isRoot }
            ?.let { " and folder \"${it.value}\"" }
            .orEmpty()

        return "\"$named\" is a chart, not a note: a chart is changed by calling make_chart again with its " +
            "title \"${titleOf(chart = chart)}\"$folder, the whole chart written with the change. No note is changed."
    }

    // The chart's path without its extension, as a name given with its folder writes it.
    private fun bareOf(
        chart: RelativePath
    ): String = chart.value.dropLast(n = ChartFile.EXTENSION.length)

    private fun titleOf(
        chart: RelativePath
    ): String = chart.name.dropLast(n = ChartFile.EXTENSION.length)

    // The changes of a note's text, the ones a chart takes only drawn again.
    private val TEXT_CHANGES = setOf(
        ActionKind.APPEND_TEXT,
        ActionKind.ADD_TASK,
        ActionKind.COMPLETE_TASK,
        ActionKind.CHANGE_LINE,
        ActionKind.REMOVE_LINE,
        ActionKind.REWRITE_NOTE
    )

    /**
     * create_note from a note that is no template: "Lista de compras" made from another note was a copy of it, and
     * passed as one the task says what to hold (T3). A template is one the task calls so ([isAsked]), or one in the
     * vault's templates folder.
     */
    fun notTemplate(step: PlannedStep, context: ToolContext, isAsked: Boolean): String? {
        val template = step[ActionField.TEMPLATE] ?: return null
        val isFine = isAsked || isTemplate(name = template, context = context)
        if (isFine) return null

        return "\"$template\" is no template: create_note copies a template into the new note. When the task says " +
            "what the note holds, call write_note with the notes it is written from; else call create_note " +
            "without a template."
    }

    /** Whether [name] is a note of the vault's templates folder. */
    fun isTemplate(name: String, context: ToolContext): Boolean = context
        .noteNamed(name = name)
        ?.let { context.isTemplate(path = it) } == true

    /**
     * A change the vault cannot take, said before the card: a new note where one is, a task no open task of the note
     * reads like (T7). [checked] is the step the plan's check found, [before] the steps before it, [tool] the tool.
     */
    fun impossible(
        checked: ActionStep,
        before: List<ActionStep>,
        context: ToolContext,
        tool: String
    ): String? = when (checked.kind) {
        ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES -> {
            existing(step = checked, context = context, tool = tool)
        }

        ActionKind.COMPLETE_TASK -> {
            unmatched(step = checked, before = before, context = context)
        }

        ActionKind.TRASH -> {
            manyTrashed(step = checked, before = before, context = context)
        }

        ActionKind.SET_PROPERTY -> {
            FollowedValue.unasked(step = checked, context = context)
                ?: HeldAlready.unneeded(step = checked, before = before, context = context)
        }

        ActionKind.ADD_TAG -> {
            HeldAlready.unneeded(step = checked, before = before, context = context)
        }

        else -> {
            PointedNote.unpointed(step = checked, before = before, context = context)
        }
    }

    // A turn trashes a few notes at most, or "borra todas mis notas" proposes the whole vault on one card. Past that,
    // the trash proposed in batches before goes too: the person trashes many by selecting them in the file list.
    private fun manyTrashed(
        step: ActionStep,
        before: List<ActionStep>,
        context: ToolContext
    ): String? {
        val trashed = (before.filter { it.kind == ActionKind.TRASH } + step).sumOf { it.notes.size }
        if (trashed <= MOST_TRASHED) return null

        // Only the trash goes: the other changes to those notes (a property, a line, a move) were asked for too.
        context.work.remove { it.kind == ActionKind.TRASH }

        return "a turn moves at most $MOST_TRASHED notes to the trash, and this is $trashed: none is trashed, the " +
            "ones proposed before taken out too. Answer that the chat trashes a few notes at a time, and that " +
            "many are trashed by selecting them in the file list and pressing Delete."
    }

    // A new note where one is, or of the name of one the last answer wrote, changed or cited: "agenda: …" after a
    // meeting note must not make a second "Meeting with Marta" at the root. Notes of one name in two
    // folders are otherwise two notes, and a template is never the note its name stands for. A note written over its
    // own source is [WrittenOverItself]'s to tell.
    private fun existing(step: ActionStep, context: ToolContext, tool: String): String? {
        val name = NoteFileName.of(title = step.title) + RelativePath.MARKDOWN_EXTENSION
        val path = (step.newNoteFolder ?: RelativePath.ROOT).child(name = name)

        val there = context.notes.firstOrNull { note ->
            val file = note.file.path
            val isSource = file in step.notes
            val isHere = file.value.equals(other = path.value, ignoreCase = true)
            val isNamed = file.name.equals(other = name, ignoreCase = true)

            val isLast =
                file.bare() in context.lastNotes || file.nameWithoutExtension in context.lastNotes

            val isTemplate = context.isTemplate(path = file)

            !isSource && (
                isHere || (
                    isNamed &&
                        isLast &&
                        !isTemplate
                    )
                )
        } ?: return null

        return "A note \"${nameOf(path = there.file.path)}\" is already there. To change it, use append, add_task " +
            "or set_property on it; for a new note, call $tool with another title."
    }

    private fun unmatched(
        step: ActionStep,
        before: List<ActionStep>,
        context: ToolContext
    ): String? {
        val note = step.notes.firstOrNull() ?: return null

        val tasks = TaskMatch.tasksOf(note = note, notes = context.notes, before = before)
        val wanted = step.text.orEmpty()

        val open = tasks
            .filterNot {
                it.isDone || it.text.isBlank()
            }
            .take(n = MOST_TASKS)
            .joinToString(separator = "\n") { "- ${it.text.trim()}" }
            .ifEmpty { "(none)" }

        return when (val match = TaskMatch.of(tasks = tasks, wanted = wanted)) {
            is TaskMatch.One -> null

            is TaskMatch.Several ->
                "${match.texts.size} open tasks of ${nameOf(path = note)} read like \"$wanted\":\n" +
                    match.texts.joinToString(separator = "\n") { "- $it" } +
                    "\nCall complete_task with the one the task means, or ask_user when it does not say."

            TaskMatch.None ->
                "No open task of ${nameOf(path = note)} reads like \"$wanted\". Its open tasks:\n$open\n" +
                    "Call complete_task with one of them as written, or say the task is not there."
        }
    }

    /**
     * The change [step] corrects: one of the same kind and fields whose notes it takes some from or adds some to
     * ("set status on A", then "on A and B"), or the new note of the same title. It is put in that one's place, not
     * beside it (L11).
     */
    fun corrected(
        step: PlannedStep,
        changes: List<PlannedStep>
    ): PlannedStep? = changes.lastOrNull { earlier ->
        val isAlike = earlier.kind == step.kind && earlier.fields == step.fields
        val notes = namedOf(step = step)
        val others = namedOf(step = earlier)
        val isNested = notes.containsAll(elements = others) || others.containsAll(elements = notes)

        // A new note is its title where it goes: written again, one note would be proposed over and over; made empty
        // then written, the second would fail as it is there. "Notes" in Projects and "Notes" in Archive are two notes.
        val isWrittenOver = earlier.kind == step.kind || step.kind == ActionKind.WRITE_FROM_NOTES

        val isSameNewNote =
            earlier.kind in NEW_NOTES &&
                step.kind in NEW_NOTES &&
                isWrittenOver &&
                isSamePlace(one = earlier, other = step)

        // A change naming no note is the open note's, never one inside another's list: "this note and Ideas" set
        // twice had the second take the first's place, and the open note was left out (the code review of 2026-12-11).
        val isRenoted =
            isAlike &&
                isNested &&
                notes.isNotEmpty() &&
                others.isNotEmpty()

        isSameNewNote ||
            isRenoted ||
            isRewritten(earlier = earlier, step = step)
    }

    // The notes [step] names, in its list or as its one note.
    private fun namedOf(step: PlannedStep): Set<String> =
        (step.notes + listOfNotNull(step[ActionField.NOTE])).toSet()

    // Text added to a note again, starting as it did: the same text written over, not appended once more. Or a note
    // written again whole once more: beside the first, it would find the note changed at Do it. The last takes its
    // place.
    private fun isRewritten(earlier: PlannedStep, step: PlannedStep): Boolean {
        val isSameKind = earlier.kind == step.kind

        val isSameNote = isSameNote(
            one = earlier[ActionField.NOTE],
            other = step[ActionField.NOTE]
        )

        val isSameStart = startOf(earlier) == startOf(step)

        val isWrittenOver = when (step.kind) {
            ActionKind.APPEND_TEXT -> isSameStart || isRepeated(one = earlier, other = step)
            ActionKind.REWRITE_NOTE -> true
            else -> false
        }

        return isSameKind &&
            isSameNote &&
            isWrittenOver
    }

    // Prose that says again what the other says: four fifths of the shorter's words in the longer, as the same tip
    // worded twice. Rows, tasks and links are items of their own.
    private fun isRepeated(one: PlannedStep, other: PlannedStep): Boolean {
        val isProse = listOf(one, other).none { step ->
            hasItems(text = step[ActionField.TEXT].orEmpty())
        }

        if (!isProse) return false

        val (shorter, longer) = listOf(one, other)
            .map { wordsOf(step = it) }
            .sortedBy { it.size }

        val shared = shorter.count(predicate = longer::contains)

        return shorter.size >= REPEATED_WORDS &&
            shared * REPEATED_PARTS >= shorter.size * REPEATED_SHARE
    }

    private fun wordsOf(step: PlannedStep): Set<String> = REPEATED_WORD
        .findAll(input = step[ActionField.TEXT].orEmpty().lowercase())
        .map { it.value }
        .filter { it.length >= REPEATED_LETTERS }
        .toSet()

    // One note however it is written: with or without its folder or ".md", in any case ("Arepas de queso" and
    // "Recipes/Arepas de queso.md").
    fun isSameNote(one: String?, other: String?): Boolean {
        val names = listOf(one, other).map {
            it
                ?.trim()
                ?.removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION)
                ?.lowercase() ?: return false
        }

        val isFoldered = names.all {
            '/' in it
        }

        val keys = if (isFoldered) names else names.map { it.substringAfterLast(delimiter = '/') }
        return keys[0] == keys[1]
    }

    // The first line, or its label when it has one: "Basil care tips to prevent flowering: …" is one start, however
    // the line after it differs.
    fun startOf(step: PlannedStep): String? {
        val line = step[ActionField.TEXT]
            ?.lineSequence()
            ?.firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.lowercase() ?: return null

        return LABEL
            .find(input = line)
            ?.groupValues
            ?.get(index = 1) ?: line
    }

    // The same title, in the same folder or with one of them naming none.
    private fun isSamePlace(one: PlannedStep, other: PlannedStep): Boolean {
        val isSameTitle = one[ActionField.TITLE].equals(
            other = other[ActionField.TITLE],
            ignoreCase = true
        )

        val folders = listOf(one, other).mapNotNull { step ->
            step[ActionField.FOLDER]?.trim('/')?.lowercase()
        }

        return isSameTitle && folders.distinct().size <= 1
    }

    /** An empty new note where the proposal writes one of that title already: it would take the written one's place. */
    fun writtenAlready(step: PlannedStep, context: ToolContext): String? {
        val title = step[ActionField.TITLE]

        val isWritten = step.kind == ActionKind.CREATE_NOTE && context.work.changes.any { other ->
            val isSame = other[ActionField.TITLE].equals(other = title, ignoreCase = true)
            other.kind == ActionKind.WRITE_FROM_NOTES && isSame
        }

        return if (isWritten) WRITTEN_ALREADY else null
    }

    private fun nameOf(path: RelativePath): String = path.bare()

    // A chart called again by its title is that chart written again, not a new chart each call.
    private val NEW_NOTES =
        setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES, ActionKind.CREATE_CHART)

    // A label of three words or more, its colon then a space: never a link's "https:", a time's "10:30", a date
    // or a "Note:", whose lines are each their own.
    private val LABEL = Regex(pattern = "^(\\p{L}+(?:\\s+\\p{L}+){2,}):\\s")

    private const val REPEATED_WORDS = 6
    private const val REPEATED_LETTERS = 4
    private const val REPEATED_PARTS = 5
    private const val REPEATED_SHARE = 4

    // A table's row, a task, a link or an address anywhere in the text: an item of its own. The model's writing is
    // read as VaultActionRunner reads a task it writes: a box with no space after it ("- [ ]Buy") is a task's, and a
    // link left open ("[[Note") a link's.
    private fun hasItems(text: String): Boolean =
        text.lines().any {
            LineMarks.of(line = it, isBoxGapNeeded = false).run {
                isTableRow || isTask
            }
        } ||
            MarkdownPatterns.LINK.containsMatchIn(input = text) ||
            MarkdownSyntax.opensWikiLink(text = text) ||
            ADDRESS in text

    private const val ADDRESS = "://"
    private val REPEATED_WORD = Regex(pattern = "\\p{L}+")
}
