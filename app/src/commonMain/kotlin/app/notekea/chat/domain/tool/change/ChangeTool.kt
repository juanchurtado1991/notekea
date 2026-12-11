package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.CheckPlanUseCase
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolArgument
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.ToolResult
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

/**
 * A change to the vault as a tool (step 5): it only adds a step of [kind] to the proposal confirmed on the card. A
 * step the vault cannot take (a note not there, a field left out) is not added and the result says why; nor, once,
 * a call the task's words say another tool is for ([misuse]); nor ever a change the task does not ask ([unasked]).
 */
class ChangeTool(
    override val name: String,
    override val description: String,
    private val kind: ActionKind,
    private val fields: List<ActionField>,
    private val optional: Set<ActionField> = emptySet(),
    private val misuse: (task: String, step: PlannedStep) -> String? = { _, _ -> null },
    private val unasked: (task: String, step: PlannedStep) -> String? = { _, _ -> null },
    private val checkPlan: CheckPlanUseCase = CheckPlanUseCase()
) : ChatTool {
    override val arguments = fields.map {
        ToolArgument(
            name = it.written,
            isRequired = it !in optional,
            isList = it == ActionField.NOTES,
            isValue = it == ActionField.VALUE
        )
    }

    override val effect = ToolEffect.PROPOSES

    override fun targetOf(call: ToolCall, context: ToolContext): String = fields
        .map {
            val isList = it == ActionField.NOTES
            val items = call.list(name = it.written).joinToString()
            if (isList) items else call.text(name = it.written)
        }
        .filter { it.isNotEmpty() }
        .joinToString(separator = ", ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val called = NewNoteTitle.placed(step = calledOf(call = call), notes = context.notes)

        val empty = emptyOf(call = call) ?: NoteDate.unsaid(call = call, context = context)
        if (empty != null) return ToolResult(forModel = "$name: not added. $empty")

        val written = asWritten(called = called, context = context)

        // A change put right replaces the one it corrects, so it is checked in that one's place.
        val earlier = ChangeChecks.corrected(step = written, changes = context.work.changes)
        val step = placedOf(step = written, earlier = earlier)

        // A chart is drawn once: the E4B's next calls of the same chart wrote it worse each time (a question
        // pointing at itself), so the first is kept and the model is told to finish.
        // Only a drawing that puts the chart in a folder the first did not name replaces it.
        val drawn = earlier?.takeIf {
            val isPlaced = it[ActionField.FOLDER] == null && step[ActionField.FOLDER] != null

            it.kind == ActionKind.CREATE_CHART &&
                step.kind == ActionKind.CREATE_CHART &&
                !isPlaced
        }

        if (drawn != null) {
            return ToolResult(
                forModel = "$name: not added again. The proposal holds ${describedOf(step = drawn)} already; " +
                    "it is kept. Go on with the rest of the task, or call propose when it is done."
            )
        }

        val refused = notAddedOf(
            call = call,
            step = step,
            before = context.work.changes - listOfNotNull(earlier).toSet(),
            context = context
        )

        if (refused != null) return ToolResult(forModel = refused)

        val held = heldOf(step = step, context = context)

        if (held != null) return ToolResult(forModel = held)

        return added(step = step, called = called, earlier = earlier, context = context)
    }

    // A chart drawn again in a folder the first did not name keeps the first's drawing there: the E4B drew its pros
    // and cons with headings, then again as one line with a folder, which took the chart's place (2026-12-08).
    private fun placedOf(step: PlannedStep, earlier: PlannedStep?): PlannedStep {
        val folder = step[ActionField.FOLDER] ?: return step

        val first = earlier?.takeIf {
            it.kind == ActionKind.CREATE_CHART && it[ActionField.FOLDER] == null
        }

        if (first == null || step.kind != ActionKind.CREATE_CHART) return step
        return first.copy(fields = first.fields + (ActionField.FOLDER to folder))
    }

    private fun calledOf(call: ToolCall): PlannedStep = PlannedStep(
        kind = kind,
        fields = fields
            .filter { it != ActionField.NOTES }
            .associateWith { writtenOf(call = call, field = it) }
            .filterValues {
                it.isNotEmpty() && it.lowercase() !in NONE
            },
        notes = call.list(name = ActionField.NOTES.written)
    )

    // Why the step is not added, every time: the vault cannot take it, or the task does not ask it.
    private fun notAddedOf(
        call: ToolCall,
        step: PlannedStep,
        before: List<PlannedStep>,
        context: ToolContext
    ): String? {
        // Checked with the changes before it, so a note moved into a folder the turn creates is found there.
        val checked = checkPlan(
            steps = before + step,
            notes = context.notes,
            openNote = context.openNote,
            pages = context.web.pagesRead
        )

        if (checked is Outcome.Failure) {
            ChangeChecks.chartNamed(
                problem = checked.error,
                kind = step.kind,
                context = context
            )?.let {
                return "$name: not added. $it"
            }

            val said = ChangeChecks.said(problem = checked.error, call = call)

            return "$name: not added, $said. Correct it and call $name again, or ask_user when the task does " +
                "not say."
        }

        val found = (checked as Outcome.Success).value

        val refused = refusedOf(step = step, context = context) ?: ChangeChecks.impossible(
            checked = found.last(),
            before = found.dropLast(n = 1),
            context = context
        )

        return refused?.let { "$name: not added. $it" }
    }

    // A step held once for a question: several notes for one, a name notes share, a word the task does not write.
    private fun heldOf(step: PlannedStep, context: ToolContext): String? {
        val many = manyOf(step = step, context = context)

        if (many != null) return many

        val shared = sharedOf(step = step, context = context)

        // A task its frame says means several ("tag both of my Goals 2027 notes") means each: nothing to ask.
        val isSeveral = context.frame?.isSeveral == true

        val isShared =
            shared.isNotEmpty() &&
                !isSeveral &&
                context.work.warn(about = "$name shared")

        if (isShared) {
            return "$name: not added yet. ${shared.joinToString(separator = " ")} If the task does not " +
                "say which, ask_user with them as the options; if it does, call $name again."
        }

        return unwrittenOf(step = step, context = context)
    }

    private fun added(
        step: PlannedStep,
        called: PlannedStep,
        context: ToolContext,
        earlier: PlannedStep?
    ): ToolResult {
        val replaced = earlier
            ?.let {
                context.work.replace(earlier = it, step = step)
                " It replaces the earlier ${describedOf(step = it)}."
            }
            .orEmpty()

        if (earlier == null) context.work.change(step = step)

        val proposal = context
            .work
            .changes
            .joinToString(separator = "\n") { "- ${describedOf(step = it)}" }

        val kept = step[ActionField.TAG]
            ?.takeIf { step != called }
            ?.let { " The tag is \"$it\", as the task writes it." }
            .orEmpty()

        val said = leftOutOf(step = step, called = called) + pastedOf(context = context)

        return ToolResult(
            forModel = "$name: added.$replaced$kept$said The proposal now holds:\n$proposal\nIf the task asks for a " +
                "change that is not in it, add that one; else call propose now. Add nothing the task does not ask for."
        )
    }

    // Several notes named where the task's frame says it means one, told once. A new note's notes are what it is
    // written from, not what it changes: "the garden" may take two (the loop's fifth run asked which garden note for
    // "a note Garden budget").
    private fun manyOf(step: PlannedStep, context: ToolContext): String? {
        val frame = context.frame?.takeIf { it.count == FrameCount.ONE } ?: return null

        val isMany = step.notes.size > 1 && kind != ActionKind.WRITE_FROM_NOTES
        val isWarned = isMany && context.work.warn(about = name)
        if (!isWarned) return null

        val one = frame
            .words
            ?.takeIf { it.isNotBlank() }
            ?.let { "\"$it\", one" } ?: "one note"

        val open =
            "If the task means one of them and does not say which, ask_user with them as the options; " +
                "if it means them all, call $name again."

        val next = frame.meant?.let {
            "The task means ${it.bare()}: call " +
                "$name again with only that note."
        } ?: open

        return "$name: not added yet. The task says $one, and this names ${step.notes.size} notes. $next"
    }

    // A note named by a name other notes share (Home/Budget 2026, Work/Budget 2026), its folder not in the task.
    private fun sharedOf(step: PlannedStep, context: ToolContext): List<String> {
        val frame = context.frame

        return (step.notes + listOfNotNull(step[ActionField.NOTE])).mapNotNull { named ->
            val name = named
                .substringAfterLast(delimiter = '/')
                .removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION)

            val sharing = context.notes.filter {
                it.file.path.nameWithoutExtension.equals(other = name, ignoreCase = true)
            }

            val paths = sharing.map { it.file.path }

            // The one the task's words tell apart, when it is the one called: "in the lab budget", Lab/Budget.
            val told = NamedApart.of(task = context.task, notes = sharing)?.file?.path

            val isTold = told != null &&
                told.bare().equals(
                    other = named.removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION),
                    ignoreCase = true
                )

            // Said when the frame names one of them as meant; with no frame, nothing is held back for it.
            val isSaid =
                frame == null ||
                    frame.notes.count { it in paths } == 1 ||
                    isTold

            if (paths.size < 2 || isSaid) {
                null
            } else {
                "${paths.size} notes are named \"$name\": " +
                    paths.joinToString { it.bare() } + "."
            }
        }
    }

    // A change the task does not ask, every time; a call another tool is for, once.
    private fun refusedOf(step: PlannedStep, context: ToolContext): String? {
        val template = ChangeChecks
            .notTemplate(step = step, context = context)
            ?.takeIf { kind == ActionKind.CREATE_NOTE }

        val pasted = pastedTwiceOf(step = step, context = context)
        val written = writtenAlreadyOf(step = step, context = context)
        val refused = template ?: pasted ?: written ?: unasked(context.task, step)
        if (refused != null) return refused

        // A chart's turn appends only the chart's embed ([Skill.appends]).
        val embeds = context
            .skill
            ?.appends
            ?.matches(input = step[ActionField.TEXT].orEmpty().trim())

        val isLoose = kind == ActionKind.APPEND_TEXT && embeds == false
        if (isLoose) return LOOSE_APPEND

        return misuse(context.task, step)?.takeIf { context.work.warn(about = "$name misuse") }
    }

    // The tag the task writes in place of another the model wrote for it: "travel" for "con viaje", "latina" for
    // "with latin". Changed here and said, as told to change it the models wrote the same tag again.
    private fun asWritten(called: PlannedStep, context: ToolContext): PlannedStep {
        val task = context.task

        // A folder or a template the task does not name is left out: the new note goes where the app puts it; a
        // template of the vault the task asks for, in any words, is kept. A
        // folder a change reads, as a folder's cards, is left out only beside a note it names (the E4B's cards of a
        // new note "in Biologia"); alone, the model is told to ask for it, never given the open note in its place.
        val places = when {
            kind in PLACED -> PLACES
            called[ActionField.NOTE] != null -> setOf(ActionField.FOLDER)
            else -> emptySet()
        }

        val unnamed = (optional intersect places).filter { field ->
            val value = called[field] ?: return@filter false
            val isTemplate = field == ActionField.TEMPLATE

            val isAsked =
                isTemplate && ChangeChecks.isAskedTemplate(name = value, context = context)

            !isAsked && !ChangeMisuse.isWritten(value = value, task = task)
        }

        val step = NewNoteFolder.placed(
            step = called.copy(fields = called.fields - unnamed.toSet()),
            context = context
        )

        val tag = step[ActionField.TAG]?.trim('#')

        val named = ChangeMisuse.tagNamed(task = task).takeIf { kind == ActionKind.ADD_TAG }

        val isOther =
            tag != null &&
                named != null &&
                tag.lowercase() !in task.lowercase()

        if (!isOther) return NoteDate.dated(step = step, context = context)

        return step.copy(fields = step.fields + (ActionField.TAG to named.orEmpty()))
    }

    // The text the task gives ([PastedText]) is one note's: the E4B made a note of each of its seven lines, each
    // holding all of them (a person's first use, 2026-12-04). Notes by topic are notes_from_text's.
    private fun pastedTwiceOf(step: PlannedStep, context: ToolContext): String? {
        val title = step[ActionField.TITLE]

        val isAnother =
            kind == ActionKind.CREATE_NOTE &&
                PastedText.of(request = context.task) != null &&
                context.work.changes.any { other ->
                    val isSame = other[ActionField.TITLE].equals(other = title, ignoreCase = true)
                    other.kind == ActionKind.CREATE_NOTE && !isSame
                }

        return if (isAnother) PASTED_TWICE else null
    }

    // An empty new note where the proposal writes one of that title already: it would take the written one's place.
    private fun writtenAlreadyOf(step: PlannedStep, context: ToolContext): String? {
        val title = step[ActionField.TITLE]

        val isWritten = kind == ActionKind.CREATE_NOTE && context.work.changes.any { other ->
            val isSame = other[ActionField.TITLE].equals(other = title, ignoreCase = true)
            other.kind == ActionKind.WRITE_FROM_NOTES && isSame
        }

        return if (isWritten) WRITTEN_ALREADY else null
    }

    // A new note that takes the text the task gives ([PastedText]): appended again, the E4B wrote it twice.
    private fun pastedOf(context: ToolContext): String {
        val isPasted =
            kind == ActionKind.CREATE_NOTE && PastedText.of(request = context.task) != null

        return if (isPasted) PASTED_NOTE else ""
    }

    // What [asWritten] left out of [called], said, so the model does not ask about a folder it made up itself.
    private fun leftOutOf(step: PlannedStep, called: PlannedStep): String {
        val places = listOf(ActionField.FOLDER, ActionField.TEMPLATE).mapNotNull { field ->
            val value = called[field]
            val isLeft = value != null && step[field] == null
            if (isLeft) "the ${field.written} \"$value\"" else null
        }

        if (places.isEmpty()) return ""

        val named = places.joinToString(separator = " and ")
        val after = if (kind in PLACED) PLACED_NOTE else NAMED_NOTE
        return " Left out, as the task does not name it: $named.$after"
    }

    // A tag or a property name the task does not write, told once: the task may leave the word to the model.
    private fun unwrittenOf(step: PlannedStep, context: ToolContext): String? {
        val words = context.task.lowercase()

        val unwritten = listOf(ActionField.TAG, ActionField.PROPERTY)
            .mapNotNull { step[it]?.trim('#') }
            .firstOrNull {
                it.lowercase() !in words
            } ?: return null

        if (!context.work.warn(about = "$name words")) return null

        return "$name: not added yet. The task does not write \"$unwritten\". When the task names it, use its " +
            "words as the task writes them; if the task leaves it to you, call $name again."
    }

    // A tag, a property or a value as written, without the braces and quotes of a call that broke: "{2}", "}".
    private fun writtenOf(call: ToolCall, field: ActionField): String {
        val text = call.text(name = field.written)
        return if (field in BARE) ChangeChecks.writtenOf(text = text) else text
    }

    // A field written as braces and quotes alone ("}"), said with what was written: left out, it was only "missing".
    private fun emptyOf(call: ToolCall): String? {
        val field = fields.firstOrNull {
            val written = call.text(name = it.written)

            val isEmptied = ChangeChecks.writtenOf(text = written).isEmpty()

            it in BARE &&
                written.isNotEmpty() &&
                isEmptied
        } ?: return null

        return "The ${field.written} written, \"${call.text(name = field.written)}\", holds no " +
            "${field.written}: write it as the task says it (a text, a number or true/false) and call $name again."
    }

    private fun describedOf(step: PlannedStep): String {
        val fields = step
            .fields
            .map { (field, value) -> shownOf(field = field, value = value) }
            .filter { it.isNotBlank() }
            .map { it.take(n = TARGET_CHARS) }

        return (listOf(step.kind.written) + step.notes + fields).joinToString(separator = ", ")
    }

    // A chart's steps and arrows, cut to a line, read as lost to the E4B, which wrote them again and again.
    private fun shownOf(field: ActionField, value: String): String {
        val isScript = kind == ActionKind.CREATE_CHART && field == ActionField.TEXT
        if (!isScript) return value
        val lines = value.lines().filter { it.isNotBlank() }
        val arrows = lines.count { ARROW.containsMatchIn(input = it) }

        // Ideas grouped by kind have headings and no arrow, as the charts' script reads them (`ChartScript`).
        val headings = lines.count { HEADING.containsMatchIn(input = it) }
        val isGrouped = arrows == 0 && headings >= 2
        if (isGrouped) return "$headings groups and ${lines.size - headings} ideas"
        return "${lines.size - arrows} steps and $arrows arrows"
    }

    private companion object {
        val ARROW = Regex(pattern = "-+>|→")
        val HEADING = Regex(pattern = "^\\s*(?:(?:[-*•]|\\d+[.)])\\s+)?#{1,6}\\s+\\S")
        const val TARGET_CHARS = 60

        // An append of a chart's turn that does not put the chart in a note.
        const val LOOSE_APPEND =
            "This turn draws a chart: append only puts the chart in a note, as ![[Chart title.canvas]]. A step or " +
                "an idea of the chart is added by calling make_chart again, the whole chart with it."

        // Where a new note goes: left out when the task does not name it; a due date or the notes stay as written.
        val PLACES = setOf(ActionField.FOLDER, ActionField.TEMPLATE)
        val PLACED = setOf(
            ActionKind.CREATE_NOTE,
            ActionKind.WRITE_FROM_NOTES,
            ActionKind.NOTES_FROM_TEXT,
            ActionKind.CREATE_CHART
        )
        const val PLACED_NOTE = " Notekea places the note; nothing to ask about it."
        const val NAMED_NOTE = " The change is of the note named alone."
        const val WRITTEN_ALREADY = "The proposal writes this note already. Call propose."
        const val PASTED_TWICE =
            "The text the task gives goes into one note, which the proposal holds already. Call propose; for " +
                "notes by topic, notes_from_text."
        const val PASTED_NOTE =
            " It holds the text the task gives, under its title: add nothing more to it."

        // What a model writes in a field it leaves empty: the field is left out.
        val NONE = setOf("none", "null", "n/a")
        val BARE = setOf(ActionField.TAG, ActionField.PROPERTY, ActionField.VALUE)
    }
}
