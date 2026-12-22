package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.writing.PastedText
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

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val titled = NewNoteTitle.placed(
            calledOf(call, context.task),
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

        val written = AsWritten.of(
            called,
            optional,
            context,
            words
        )

        // A change put right replaces the one it corrects, so it is checked in that one's place.
        val earlier = ChangeChecks.corrected(written, context.work.changes)
        val step = placedOf(written, earlier)

        // A chart drawn again in the turn replaces its first drawing, one chart kept, as any change put right
        // does: a chart redrawn without a step made up takes the first one's place.
        val refused = notAddedOf(
            call,
            step,
            context.work.changes - listOfNotNull(earlier).toSet(),
            context,
            words
        )

        if (refused != null) return ToolResult(refused)

        val again = ChangeAgain.heldOf(
            step,
            context,
            name,
            earlier
        )

        if (again != null) return ToolResult(again)

        val held = heldOf(step, context)

        if (held != null) return ToolResult(held)

        return added(step, called, earlier = earlier, context = context)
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

    private fun calledOf(call: ToolCall, task: String): PlannedStep = PlannedStep(
        kind,
        fields
            .filter { it != ActionField.NOTES }
            .associateWith { writtenOf(call, it) }
            .filterValues { isFilled(it, task) },
        call.list(ActionField.NOTES.written)
    )

    // Whether [value] fills its field: what a model writes in one it leaves empty ("none", "null", "n/a") does not,
    // unless [task] writes it as the value ("set priority to none" was refused as no value, the code review of
    // 2026-12-11).
    private fun isFilled(value: String, task: String): Boolean {
        val isNone = value.lowercase() in NONE
        return value.isNotEmpty() && (!isNone || ChangeMisuse.isWritten(value, task))
    }

    // Why the step is not added, every time: the vault cannot take it, or the task does not ask it.
    private suspend fun notAddedOf(
        call: ToolCall,
        step: PlannedStep,
        before: List<PlannedStep>,
        context: ToolContext,
        words: NewNoteWords
    ): String? {
        // Checked with the changes before it, so a note moved into a folder the turn creates is found there.
        val checked = checkPlan(
            before + step,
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
                    return "$name: not added. $it"
                }

            val said = ChangeChecks.said(checked.error, call)

            return "$name: not added, $said. Correct it and call $name again, or ask_user when the task does " +
                "not say."
        }

        val found = (checked as Outcome.Success).value

        val refused = refusedOf(
            step,
            context,
            words
        ) ?: ChangeChecks.impossible(
            found.last(),
            found.dropLast(1),
            context,
            name
        )

        return refused?.let { "$name: not added. $it" }
    }

    // A step held once for a question: several notes for one, a name notes share, a word the task does not write.
    private fun heldOf(step: PlannedStep, context: ToolContext): String? {
        val many = manyOf(step, context)

        if (many != null) return many

        val shared = sharedOf(step, context)

        // A task its frame says means several ("tag both of my Goals 2027 notes") means each: nothing to ask.
        val isSeveral = context.frame?.isSeveral == true

        val isShared =
            shared.isNotEmpty() &&
                !isSeveral &&
                context.work.warn("$name shared")

        if (isShared) {
            return "$name: not added yet. ${shared.joinToString(" ")} If the task does not " +
                "say which, ask_user with them as the options; if it does, call $name again."
        }

        return UnwrittenWords.of(name, step, context)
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

        val said = leftOutOf(step = step, called = called) + pastedOf(context) +
            tickLeftOf(context)

        return ToolResult(
            "$name: added.$replaced$kept$said The proposal now holds:\n$proposal\nIf the task asks for a " +
                "change that is not in it, add that one; else call propose now. Add nothing the task does not ask for."
        )
    }

    // Several notes named where the task's frame says it means one, told once. A new note's notes are what it is
    // written from, not what it changes: "the garden" may take two (the loop's fifth run asked which garden note for
    // "a note Garden budget").
    private fun manyOf(step: PlannedStep, context: ToolContext): String? {
        val frame = context.frame?.takeIf { it.count == FrameCount.ONE } ?: return null

        val isMany = FolderWhole.isSeveral(step, context)
        val isWarned = isMany && context.work.warn(name)
        if (!isWarned) return null

        val one = frame
            .words
            ?.takeIf { it.isNotBlank() }
            ?.let { "\"$it\", one" } ?: "one note"

        val open = "If the task means one of them and does not say which, ask_user with them as the options; " +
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
                .removeSuffix(RelativePath.MARKDOWN_EXTENSION)

            val sharing = context.notes.filter {
                it.file.path.nameWithoutExtension
                    .equals(name, true)
            }

            val paths = sharing.map { it.file.path }

            // The one the task's words tell apart, when it is the one called: "in the lab budget", Lab/Budget.
            val told = NamedApart.of(context.task, sharing)?.file?.path

            val isTold = told != null &&
                told.bare().equals(
                    named.removeSuffix(RelativePath.MARKDOWN_EXTENSION),
                    true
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

    // A folder no one named, beside the changes the proposal holds, is left out, not asked about: "ok save that"
    // makes the note and asks nothing of a folder of its title.
    private fun unaskedOf(step: PlannedStep, context: ToolContext): String? {
        val refused = unasked(context.task, step) ?: return null

        val isBeside =
            kind == ActionKind.CREATE_FOLDER &&
                context.work.changes.isNotEmpty() &&
                context.reading?.place == ""

        return if (isBeside) FOLDER_LEFT_OUT else refused
    }

    // A change the task does not ask, every time; a call another tool is for, once.
    private suspend fun refusedOf(
        step: PlannedStep,
        context: ToolContext,
        words: NewNoteWords
    ): String? {
        val template = ChangeChecks
            .notTemplate(
                step,
                context,
                words.template.isNotEmpty()
            )?.takeIf { kind == ActionKind.CREATE_NOTE }

        val pasted = pastedTwiceOf(step, context)
        val written = ChangeChecks.writtenAlready(step, context)
        val refused = template ?: pasted ?: written ?: unaskedOf(step, context)
        if (refused != null) return refused

        val otherwise = AskedOtherwise.heldOf(step, context)
            ?: AnswerItemsLost.heldOf(step, context)

        if (otherwise != null) return otherwise

        // A chart's turn appends only the chart's embed ([Skill.appends]).
        val embeds = context
            .skill
            ?.appends
            ?.matches(step[ActionField.TEXT].orEmpty().trim())

        val isLoose = kind == ActionKind.APPEND_TEXT && embeds == false
        if (isLoose) return LOOSE_APPEND

        val wrong = misuse(context.task, step)
            ?: ChangeMisuse.emptyNote(context.task, step, words)

        return wrong?.takeIf { context.work.warn("$name misuse") }
    }

    // The text the task gives ([PastedText]) is one note's, not a note of each of its lines, each holding all of
    // them. Notes by topic are notes_from_text's.
    private fun pastedTwiceOf(step: PlannedStep, context: ToolContext): String? {
        val title = step[ActionField.TITLE]

        val isAnother =
            kind == ActionKind.CREATE_NOTE &&
                PastedText.of(request = context.task) != null &&
                context.work.changes.any { other ->
                    val isSame = other[ActionField.TITLE].equals(title, true)
                    other.kind == ActionKind.CREATE_NOTE && !isSame
                }

        return if (isAnother) PASTED_TWICE else null
    }

    // A new note that takes the text the task gives ([PastedText]): appended again, it would be written twice.
    private fun pastedOf(context: ToolContext): String {
        val isPasted = kind == ActionKind.CREATE_NOTE && PastedText.of(request = context.task) != null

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
        val after = if (kind in AsWritten.PLACED) PLACED_NOTE else NAMED_NOTE
        return " Left out, as the task does not name it: $named.$after"
    }

    // A tag, a property or a value as written, without the braces and quotes of a call that broke: "{2}", "}".
    private fun writtenOf(call: ToolCall, field: ActionField): String {
        val text = call.text(field.written)
        return if (field in BARE) ChangeChecks.writtenOf(text) else text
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
        val isScript = kind == ActionKind.CREATE_CHART && field == ActionField.TEXT
        if (!isScript) return value
        return ChartShown.of(value)
    }

    private companion object {
        const val TICKS_NOTHING =
            " A rewrite leaves each task's box as it is: call complete_task now for the one the task asks done."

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
        const val PASTED_TWICE =
            "The text the task gives goes into one note, which the proposal holds already. Call propose; for " +
                "notes by topic, notes_from_text."
        const val PASTED_NOTE = " It holds the text the task gives, under its title: add nothing more to it."

        // What a model writes in a field it leaves empty: the field is left out.
        val NONE = setOf("none", "null", "n/a")
        val BARE = setOf(ActionField.TAG, ActionField.PROPERTY, ActionField.VALUE)
    }
}
