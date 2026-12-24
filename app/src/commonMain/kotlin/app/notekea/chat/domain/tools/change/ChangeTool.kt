package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.tools.app.YearlessDay
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate

/**
 * A change to the vault as a tool: it only adds a step of [kind] to the proposal on the card. A step the vault cannot
 * take, a call meant for another tool ([misuse], once) or a change the task does not ask ([unasked]) is not added and
 * the result says why.
 */
class ChangeTool(
    override val name: String,
    override val description: String,
    private val kind: ActionKind,
    private val fields: List<ActionField>,
    private val optional: Set<ActionField> = emptySet(),
    private val misuse: (task: TurnTask, step: PlannedStep) -> Refusal? = { _, _ -> null },
    private val unasked: (task: TurnTask, step: PlannedStep) -> Refusal? = { _, _ -> null },
    private val checkPlan: CheckPlanUseCase = CheckPlanUseCase()
) : ChatTool {
    override val arguments = fields.map {
        ToolArgument(
            it.written,
            it !in optional,
            it == ActionField.NOTES,
            it == ActionField.VALUE,
            isDay = it == ActionField.DUE,
            isFlag = it == ActionField.TRANSLATED
        )
    }

    override val effect = ToolEffect.PROPOSES

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = fields
        .filter { it != ActionField.TRANSLATED }
        .map {
            val isList = it == ActionField.NOTES
            val items = call.list(it.written).joinToString()
            if (isList) items else shownIn(call, it, context)
        }.filter { it.isNotEmpty() }
        .joinToString(", ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult = run(call, context, null)

    /** As [run], in the place of [corrects], the proposal's change the caller knows this one puts right. */
    suspend fun run(call: ToolCall, context: ToolContext, corrects: PlannedStep?): ToolResult {
        val titled = NewNoteTitle.placed(
            calledOf(call, context),
            context.notes
        )

        val words = AsWritten.wordsOf(titled, context)

        val called = TemplateNote.of(
            titled,
            context,
            words.template.isNotEmpty()
        )

        val empty = emptyOf(call)
        if (empty != null) return ToolResult("$name: not added. $empty")

        val due = titled[ActionField.DUE]
        val isUnread = due != null && CalendarDate.ofExactIso(due) == null
        if (isUnread) return ToolResult("$name: not added. ${DayCode.unread(due)}")

        val written = UnaskedDue.of(
            AsWritten.of(
                called,
                optional,
                context,
                words
            ),
            context
        )

        // A change put right replaces the one it corrects, so it is checked in that one's place.
        val earlier = corrects ?: ChangeChecks.corrected(written, context.work.changes)
        val step = placedOf(written, earlier)

        // A chart drawn again in the turn replaces its first drawing, one chart kept, as any change put right
        // does: a chart redrawn without a step made up takes the first one's place.
        val refused = notAddedOf(
            call,
            step,
            context,
            words,
            earlier
        )

        if (refused != null) return toldOf(refused, context)

        // Held once for a question: notes the task may not mean, a word it does not write, a page not cited.
        val held = AppendedAgain
            .heldOf(
                step,
                context,
                name,
                earlier
            )?.let { Refusal(it) }
            ?: MeantNotes.heldOf(step, context, name)
            ?: UnwrittenWords.of(name, step, context)?.let { Refusal(it) }
            ?: PageUncited.heldOf(step, context, name)?.let { Refusal(it) }

        if (held != null) return toldOf(held, context)

        return added(step, called, earlier = earlier, context = context)
    }

    // A refusal that sends the model to the person is marked so: the question it then asks is not held back.
    private fun toldOf(refused: Refusal, context: ToolContext): ToolResult {
        refused.dropped?.let { dropped -> context.work.remove { it.kind == dropped } }
        return ToolResult(refused.said, isAsking = refused.isAsking)
    }

    // A chart drawn again keeps its new drawing, in the folder the first named when it names none: the drawing put
    // right in the task's folder never lands where the app puts charts.
    private fun placedOf(step: PlannedStep, earlier: PlannedStep?): PlannedStep {
        if (step.kind != ActionKind.CREATE_CHART || step[ActionField.FOLDER] != null) return step

        val folder = earlier
            ?.takeIf {
                it.kind == ActionKind.CREATE_CHART
            }?.get(ActionField.FOLDER) ?: return step

        return step.copy(fields = step.fields + (ActionField.FOLDER to folder))
    }

    private fun calledOf(call: ToolCall, context: ToolContext): PlannedStep = PlannedStep(
        kind,
        fields
            .filter { it != ActionField.NOTES }
            .associateWith { writtenOf(call, it, context) }
            .filterValues { isFilled(it, context.task) },
        call.list(ActionField.NOTES.written)
    )

    // Whether [value] fills its field: what a model writes in one it leaves empty ("none", "null", "n/a") does not,
    // unless [task] writes it as the value ("set priority to none" was refused as no value, the code review of
    // 2026-12-11).
    private fun isFilled(value: String, task: TurnTask): Boolean {
        val isNone = value.lowercase() in NONE
        return value.isNotEmpty() && (!isNone || ChangeMisuse.isWritten(value, task.words))
    }

    // Why the step is not added, every time: the vault cannot take it, or the task does not ask it.
    private suspend fun notAddedOf(
        call: ToolCall,
        step: PlannedStep,
        context: ToolContext,
        words: NewNoteWords,
        earlier: PlannedStep?
    ): Refusal? {
        // Checked with the changes before it, so a note moved into a folder the turn creates is found there.
        val checked = checkPlan(
            context.work.changes - listOfNotNull(earlier).toSet() + step,
            context.notes,
            context.openNote,
            context.web.pagesRead,
            context.charts
        )

        if (checked is Outcome.Failure) {
            ChangeChecks
                .chartNamed(
                    checked.error,
                    step.kind,
                    context
                )?.let {
                    return Refusal("$name: not added. $it")
                }

            val said = ChangeChecks.said(checked.error, call)

            return Refusal(
                "$name: not added, $said. Correct it and call $name again, or ask_user when the task does not say.",
                isAsking = true
            )
        }

        val found = (checked as Outcome.Success).value

        val refused = refusedOf(
            step,
            context,
            words
        ) ?: ChangeChecks.impossible(
            found.last(),
            found.dropLast(1),
            context
        )

        if (refused != null) return refused.copy(said = "$name: not added. ${refused.said}")

        val held = NewNoteCheck.heldOf(
            step,
            found.last(),
            context,
            name,
            earlier
        ) ?: ChangeMisuse
            .emptyNote(context.task, step, words)
            ?.takeIf { isFirstMisuse(context) }
            ?.let { "$name: not added. $it" }

        return held?.let { Refusal(it) }
    }

    private fun added(
        step: PlannedStep,
        called: PlannedStep,
        context: ToolContext,
        earlier: PlannedStep?
    ): ToolResult {
        val replaced = earlier
            ?.let {
                context.work.replace(it, step)
                " It replaces the earlier ${describedOf(it)}."
            }.orEmpty()

        if (earlier == null) context.work.change(step)

        val proposal = context
            .work
            .changes
            .joinToString("\n") { "- ${describedOf(it)}" }

        val kept = step[ActionField.TAG]
            ?.takeIf { step != called }
            ?.let { " The tag is \"$it\", as the task writes it." }
            .orEmpty()

        val said = leftOutOf(step = step, called = called) + dueLeftOf(step, called) +
            pastedOf(context) + tickLeftOf(context)

        return ToolResult(
            "$name: added.$replaced$kept$said The proposal now holds:\n$proposal\nIf the task asks for a " +
                "change that is not in it, add that one; else call propose now. Add nothing the task does not ask for."
        )
    }

    // A folder no one named, beside the changes the proposal holds, is left out, not asked about: "ok save that"
    // makes the note and asks nothing of a folder of its title.
    private fun unaskedOf(step: PlannedStep, context: ToolContext): Refusal? {
        val refused = unasked(context.task, step) ?: return null

        val isBeside =
            kind == ActionKind.CREATE_FOLDER &&
                context.work.changes.isNotEmpty() &&
                context.reading?.place == ""

        return if (isBeside) Refusal(FOLDER_LEFT_OUT) else refused
    }

    // A change the task does not ask, every time; a call another tool is for, once.
    private suspend fun refusedOf(
        step: PlannedStep,
        context: ToolContext,
        words: NewNoteWords
    ): Refusal? {
        val template = ChangeChecks
            .notTemplate(
                step,
                context,
                words.template.isNotEmpty()
            )?.takeIf { kind == ActionKind.CREATE_NOTE }
            ?.let { Refusal(it) }

        val refused = template ?: unaskedOf(step, context)
        if (refused != null) return refused

        val otherwise = AskedOtherwise.heldOf(step, context)
            ?: AnswerItemsLost.heldOf(step, context)

        if (otherwise != null) return Refusal(otherwise)

        // A chart's turn appends only the chart's embed ([Skill.appends]).
        val embeds = context
            .skill
            ?.appends
            ?.matches(step[ActionField.TEXT].orEmpty().trim())

        val isLoose = kind == ActionKind.APPEND_TEXT && embeds == false
        if (isLoose) return Refusal(LOOSE_APPEND)

        return misuse(context.task, step)?.takeIf { isFirstMisuse(context) }
    }

    // Whether a call another tool is for was not told yet: it is told once.
    private fun isFirstMisuse(context: ToolContext): Boolean = context.work.told.add(Told.MISUSE, name)

    // A new note that takes the text the task gives ([TurnTask.given]): appended again, it would be written twice.
    private fun pastedOf(context: ToolContext): String {
        val isPasted = kind == ActionKind.CREATE_NOTE && context.task.given != null

        return if (isPasted) PASTED_NOTE else ""
    }

    // A rewrite keeps every box as the note has it ([RewriteKept]), so a task asked done beside it is done after it.
    private fun tickLeftOf(context: ToolContext): String {
        val isLeft =
            kind == ActionKind.REWRITE_NOTE &&
                AskedChange.FINISH_TASK in context.reading?.changes.orEmpty() &&
                context.work.changes.none { it.kind == ActionKind.COMPLETE_TASK }

        return if (isLeft) TICKS_NOTHING else ""
    }

    // What [asWritten] left out of [called], said, so the model does not ask about a folder it made up itself.
    private fun leftOutOf(step: PlannedStep, called: PlannedStep): String {
        val places = listOf(ActionField.FOLDER, ActionField.TEMPLATE).mapNotNull { field ->
            val value = called[field]
            val isLeft = value != null && step[field] == null
            if (isLeft) "the ${field.written} \"$value\"" else null
        }

        if (places.isEmpty()) return ""

        val named = places.joinToString(" and ")
        val after = if (kind in ActionKind.NEW_FILES) PLACED_NOTE else NAMED_NOTE
        return " Left out, as the task does not name it: $named.$after"
    }

    // Said as it is added: the card's line, written after, would tell of a day the task does not have.
    private fun dueLeftOf(step: PlannedStep, called: PlannedStep): String {
        val isLeft = called[ActionField.DUE] != null && step[ActionField.DUE] == null
        return if (isLeft) UNDATED else ""
    }

    // A tag, a property or a value as written, without the braces and quotes of a call that broke: "{2}", "}". A due
    // day as its date, the last of a week or a month.
    private fun writtenOf(call: ToolCall, field: ActionField, context: ToolContext): String {
        val text = call.text(field.written)

        return when (field) {
            in BARE -> ChangeChecks.writtenOf(text)
            ActionField.DUE -> dueOf(text, context.today)
            ActionField.TEXT -> if (kind == ActionKind.COMPLETE_TASK) settledTaskOf(call, context) ?: text else text
            else -> text
        }
    }

    // The open task the frame settled, as its note writes it; null when it settled none, or the proposal ticks it.
    private fun settledTaskOf(call: ToolCall, context: ToolContext): String? {
        val note = context.noteNamed(call.text(ActionField.NOTE.written))
        val entry = context.frame?.entryOf(note)?.let { LineEdit.textOf(it) } ?: return null

        val ticked = context.work.changes
            .filter { it.kind == ActionKind.COMPLETE_TASK }
            .map { it[ActionField.TEXT] }

        return context.notes
            .firstOrNull { it.file.path == note }
            ?.metadata
            ?.tasks
            .orEmpty()
            .filter { !it.isDone && it.text !in ticked }
            .firstOrNull { it.text.trim() == entry }
            ?.text
    }

    // What the person is shown of a field: the words written, a due day as its date.
    private fun shownIn(call: ToolCall, field: ActionField, context: ToolContext): String =
        if (field == ActionField.DUE) writtenOf(call, field, context) else call.text(field.written)

    private fun dueOf(code: String, today: CalendarDate?): String {
        val span = today?.let { YearlessDay.aheadOf(code, it) } ?: DayCode.of(code, null)
        return span?.last?.iso ?: code
    }

    // A field written as braces and quotes alone ("}"), said with what was written: left out, it was only "missing".
    private fun emptyOf(call: ToolCall): String? {
        val field = fields.firstOrNull {
            val written = call.text(it.written)

            val isEmptied = ChangeChecks.writtenOf(written).isEmpty()

            it in BARE &&
                written.isNotEmpty() &&
                isEmptied
        } ?: return null

        return "The ${field.written} written, \"${call.text(field.written)}\", holds no " +
            "${field.written}: write it as the task says it (a text, a number or true/false) and call $name again."
    }

    private fun describedOf(step: PlannedStep): String {
        val fields = step
            .fields
            .map { (field, value) -> shownOf(field, value) }
            .filter { it.isNotBlank() }
            .map { ShownText.of(it, TARGET_CHARS) }

        return (listOf(step.kind.written) + step.notes + fields).joinToString(", ")
    }

    // A chart's steps and arrows, shown whole: cut to a line, they read as lost, and a model writes them again.
    private fun shownOf(field: ActionField, value: String): String {
        if (field == ActionField.TRANSLATED) return if (value.toBoolean()) field.written else ""
        val isScript = kind == ActionKind.CREATE_CHART && field == ActionField.TEXT
        if (!isScript) return value
        return ChartShown.of(value)
    }

    private companion object {
        const val TICKS_NOTHING =
            " A rewrite leaves each task's box as it is: call complete_task now for the one the task asks done."

        const val UNDATED = " The task has no due day, as the request names none: do not say it has one."

        const val TARGET_CHARS = 60

        // A folder no one named, beside the changes asked: nothing to ask about.
        const val FOLDER_LEFT_OUT =
            "create_folder: not added. The task names no folder, and the proposal holds what it asks: " +
                "Notekea places the note. Call propose."

        // An append of a chart's turn that does not put the chart in a note.
        const val LOOSE_APPEND =
            "This turn draws a chart: append only puts the chart in a note, as ![[Chart title.canvas]]. A step or " +
                "an idea of the chart is added by calling make_chart again, the whole chart with it."

        const val PLACED_NOTE = " Notekea places the note; nothing to ask about it."
        const val NAMED_NOTE = " The change is of the note named alone."
        const val PASTED_NOTE = " It holds the text the task gives, under its title: add nothing more to it."

        // What a model writes in a field it leaves empty: the field is left out.
        val NONE = setOf("none", "null", "n/a")
        val BARE = setOf(ActionField.TAG, ActionField.PROPERTY, ActionField.VALUE)
    }
}
