package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.Outcome
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.AskedChange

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
            it == ActionField.VALUE
        )
    }

    override val effect = ToolEffect.PROPOSES

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = fields
        .map {
            val isList = it == ActionField.NOTES
            val items = call.list(it.written).joinToString()
            if (isList) items else call.text(it.written)
        }.filter { it.isNotEmpty() }
        .joinToString(", ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult = run(call, context, place = null)

    internal suspend fun run(call: ToolCall, context: ToolContext, place: StepPlace?): ToolResult {
        val titled = NewNoteTitle.placed(calledOf(call, context, place?.section), context.notes)

        val words = AsWritten.wordsOf(titled, context)

        val called = TemplateNote.of(
            titled,
            context,
            words.template.isNotEmpty()
        )

        val empty = emptyOf(call)
        if (empty != null) return ToolResult("$name: not added. $empty")

        val written = UnaskedDue.settled(
            AsWritten.of(
                called,
                optional,
                context,
                words
            ),
            context
        )

        val earlier = if (place == null) ChangeChecks.corrected(written, context.work.changes) else place.corrects
        val step = placedOf(written, earlier)

        val refused = notAddedOf(
            call,
            step,
            context,
            words,
            earlier
        )

        val untaken = refused ?: UnwrittenValue.refusedOf(name, step, context)
        if (untaken != null) return toldOf(untaken, context)

        val held = AppendedAgain
            .heldOf(
                step,
                context,
                name,
                earlier
            )?.let { Refusal(it) }
            ?: MeantNotes.heldOf(step, context, name)
            ?: UnwrittenWords.of(name, step, context)?.let { Refusal(it) }
            ?: UnkeptHour.heldOf(name, step, context)?.let { Refusal(it) }

        if (held != null) return toldOf(held, context)

        return added(step, called, earlier = earlier, context = context)
    }

    private fun toldOf(refused: Refusal, context: ToolContext): ToolResult {
        refused.dropped?.let { dropped -> context.work.remove { it.kind == dropped } }
        return ToolResult(refused.said, isOnce = refused.isOnce)
    }

    // A chart redrawn keeps the first one's folder, or it lands where the app puts charts.
    private fun placedOf(step: PlannedStep, earlier: PlannedStep?): PlannedStep {
        if (step.kind != ActionKind.CREATE_CHART || step[ActionField.FOLDER] != null) return step

        val folder = earlier
            ?.takeIf {
                it.kind == ActionKind.CREATE_CHART
            }?.get(ActionField.FOLDER) ?: return step

        return step.copy(fields = step.fields + (ActionField.FOLDER to folder))
    }

    private fun calledOf(call: ToolCall, context: ToolContext, section: String?): PlannedStep {
        val written = fields
            .filter { it != ActionField.NOTES }
            .associateWith { writtenOf(call, it) }
            .filterValues { it.isNotEmpty() }

        val place = section?.let { mapOf(ActionField.SECTION to it) }.orEmpty()
        return PlannedStep(kind, written + place, call.list(ActionField.NOTES.written))
    }

    private suspend fun notAddedOf(
        call: ToolCall,
        step: PlannedStep,
        context: ToolContext,
        words: NewNoteWords,
        earlier: PlannedStep?
    ): Refusal? {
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

            val said = ChangeChecks.said(checked.error)

            return Refusal(
                "$name: not added, $said. Correct it and call $name again, or ask_user when the task does not say."
            )
        }

        val found = (checked as Outcome.Success).value

        val there = HeldAlready.taskOf(found.last(), found.dropLast(1), context)

        val refused = there ?: refusedOf(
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
                context.work.replace(it, AppendedAgain.inPlaceOf(it, step))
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

        val said = leftOutOf(step = step, called = called) + pastedOf(context) +
            tickLeftOf(context)

        return ToolResult(
            "$name: added.$replaced$kept$said The proposal now holds:\n$proposal\nIf the task asks for a " +
                "change that is not in it, add that one; else call propose now. Add nothing the task does not ask for."
        )
    }

    private fun unaskedOf(step: PlannedStep, context: ToolContext): Refusal? {
        val refused = unasked(context.task, step) ?: return null

        val isBeside =
            kind == ActionKind.CREATE_FOLDER &&
                context.work.changes.isNotEmpty() &&
                context.reading?.place == ""

        return if (isBeside) Refusal(FOLDER_LEFT_OUT) else refused
    }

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

        val embeds = context
            .skill
            ?.appends
            ?.matches(step[ActionField.TEXT].orEmpty().trim())

        val isLoose = kind == ActionKind.APPEND_TEXT && embeds == false
        if (isLoose) return Refusal(LOOSE_APPEND)

        return misuse(context.task, step)?.takeIf { isFirstMisuse(context) }
    }

    private fun isFirstMisuse(context: ToolContext): Boolean = context.work.told.add(Told.MISUSE, name)

    private fun pastedOf(context: ToolContext): String {
        val isPasted = kind == ActionKind.CREATE_NOTE && context.task.given != null

        return if (isPasted) PASTED_NOTE else ""
    }

    private fun tickLeftOf(context: ToolContext): String {
        val isLeft =
            kind == ActionKind.REWRITE_NOTE &&
                AskedChange.FINISH_TASK in context.reading?.changes.orEmpty() &&
                context.work.changes.none { it.kind == ActionKind.COMPLETE_TASK }

        return if (isLeft) TICKS_NOTHING else ""
    }

    private fun leftOutOf(step: PlannedStep, called: PlannedStep): String {
        val places = listOf(ActionField.FOLDER, ActionField.TEMPLATE).mapNotNull { field ->
            val value = called[field]
            val isLeft = value != null && step[field] == null
            if (isLeft) "the ${field.written} \"$value\"" else null
        }

        val isUndated = called[ActionField.DUE] != null && step[ActionField.DUE] == null
        if (isUndated) return UNDATED_TASK
        if (places.isEmpty()) return ""

        val named = places.joinToString(" and ")
        val after = if (kind in ActionKind.NEW_FILES) PLACED_NOTE else NAMED_NOTE
        return " Left out, as the task does not name it: $named.$after"
    }

    private fun writtenOf(call: ToolCall, field: ActionField): String {
        val text = call.text(field.written)
        return if (field in BARE) ChangeChecks.writtenOf(text) else text
    }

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

    private fun shownOf(field: ActionField, value: String): String {
        val isScript = kind == ActionKind.CREATE_CHART && field == ActionField.TEXT
        if (!isScript) return value
        return ChartShown.of(value)
    }

    private companion object {
        const val TICKS_NOTHING =
            " A rewrite leaves each task's box as it is: call complete_task now for the one the task asks done."

        const val TARGET_CHARS = 60

        const val FOLDER_LEFT_OUT =
            "create_folder: not added. The task names no folder, and the proposal holds what it asks: " +
                "Notekea places the note. Call propose."

        const val LOOSE_APPEND =
            "This turn draws a chart: append only puts the chart in a note, as ![[Chart title.canvas]]. A step or " +
                "an idea of the chart is added by calling make_chart again, the whole chart with it."

        const val UNDATED_TASK =
            " It has no due day: no line you were given gives this task that day. Say none in the summary."

        const val PLACED_NOTE = " Notekea places the note; nothing to ask about it."
        const val NAMED_NOTE = " The change is of the note named alone."
        const val PASTED_NOTE = " It holds the text the task gives, under its title: add nothing more to it."

        val BARE = setOf(ActionField.TAG, ActionField.PROPERTY, ActionField.VALUE)
    }
}
