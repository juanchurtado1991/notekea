package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.route.AskedChange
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
import app.notekea.core.notes.domain.TextFolder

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

    override suspend fun targetOf(call: ToolCall, context: ToolContext): String = fields
        .map {
            val isList = it == ActionField.NOTES
            val items = call.list(name = it.written).joinToString()
            if (isList) items else call.text(name = it.written)
        }
        .filter { it.isNotEmpty() }
        .joinToString(separator = ", ")

    override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
        val titled = NewNoteTitle.placed(step = calledOf(call = call), notes = context.notes)

        val words = AsWritten.wordsOf(step = titled, context = context)

        val called = TemplateNote.of(
            step = titled,
            context = context,
            isAsked = words.template.isNotEmpty()
        )

        val empty = emptyOf(call = call)
        if (empty != null) return ToolResult(forModel = "$name: not added. $empty")

        val written = AsWritten.of(
            called = called,
            optional = optional,
            context = context,
            words = words
        )

        // A change put right replaces the one it corrects, so it is checked in that one's place.
        val earlier = ChangeChecks.corrected(step = written, changes = context.work.changes)
        val step = placedOf(step = written, earlier = earlier)

        // A chart drawn again in the turn replaces its first drawing, one chart kept, as any change put right
        // does: the 12B redrew the arepas without the step it had made up (third held-out batch 6, 2026-12-10).
        // The E4B's redrawings were worse (2026-12-06); it has left the app.
        val refused = notAddedOf(
            call = call,
            step = step,
            before = context.work.changes - listOfNotNull(earlier).toSet(),
            context = context,
            words = words
        )

        if (refused != null) return ToolResult(forModel = refused)

        val again = ChangeAgain.heldOf(
            step = step,
            context = context,
            tool = name,
            earlier = earlier
        )

        if (again != null) return ToolResult(forModel = again)

        val held = heldOf(step = step, context = context)

        if (held != null) return ToolResult(forModel = held)

        return added(step = step, called = called, earlier = earlier, context = context)
    }

    // A chart drawn again keeps its new drawing, in the folder the first named when it names none (review of the
    // redraw fix): the drawing put right in the task's folder never lands where the app puts charts.
    private fun placedOf(step: PlannedStep, earlier: PlannedStep?): PlannedStep {
        if (step.kind != ActionKind.CREATE_CHART || step[ActionField.FOLDER] != null) return step

        val folder = earlier?.takeIf {
            it.kind == ActionKind.CREATE_CHART
        }?.get(ActionField.FOLDER) ?: return step

        return step.copy(fields = step.fields + (ActionField.FOLDER to folder))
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
        context: ToolContext,
        words: NewNoteWords
    ): String? {
        // Checked with the changes before it, so a note moved into a folder the turn creates is found there.
        val checked = checkPlan(
            steps = before + step,
            notes = context.notes,
            openNote = context.openNote,
            pages = context.web.pagesRead,
            charts = context.charts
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

        val refused = refusedOf(
            step = step,
            context = context,
            words = words
        ) ?: ChangeChecks.impossible(
            checked = found.last(),
            before = found.dropLast(n = 1),
            context = context,
            tool = name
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

        return UnwrittenWords.of(tool = name, step = step, context = context)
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

        val said = leftOutOf(step = step, called = called) + pastedOf(context = context) +
            tickLeftOf(context = context)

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

        val isMany = FolderWhole.isSeveral(step = step, context = context)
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

    // A folder no one named, beside the changes the proposal holds, is left out, not asked about: "ok save that"
    // made the note, then asked where to put a folder of its title (held-out 12, 2026-12-11).
    private fun unaskedOf(step: PlannedStep, context: ToolContext): String? {
        val refused = unasked(context.task, step) ?: return null

        val isBeside =
            kind == ActionKind.CREATE_FOLDER &&
                context.work.changes.isNotEmpty() &&
                context.reading?.place == ""

        return if (isBeside) FOLDER_LEFT_OUT else refused
    }

    // A change the task does not ask, every time; a call another tool is for, once.
    private fun refusedOf(step: PlannedStep, context: ToolContext, words: NewNoteWords): String? {
        val template = ChangeChecks
            .notTemplate(
                step = step,
                context = context,
                isAsked = words.template.isNotEmpty()
            )
            ?.takeIf { kind == ActionKind.CREATE_NOTE }

        val pasted = pastedTwiceOf(step = step, context = context)
        val written = ChangeChecks.writtenAlready(step = step, context = context)
        val refused = template ?: pasted ?: written ?: unaskedOf(step = step, context = context)
        if (refused != null) return refused

        // A task no one asked for is refused each time it is tried, another change once.
        val otherwise = AskedOtherwise.of(
            kind = kind,
            asked = context.reading?.changes.orEmpty(),
            waiting = context.waiting
        )?.takeIf {
            val isWarned =
                kind == ActionKind.ADD_TASK || context.work.warn(about = "$name otherwise")

            !isUnderPlace(step = step, context = context) && isWarned
        }

        if (otherwise != null) return otherwise

        // A chart's turn appends only the chart's embed ([Skill.appends]).
        val embeds = context
            .skill
            ?.appends
            ?.matches(input = step[ActionField.TEXT].orEmpty().trim())

        val isLoose = kind == ActionKind.APPEND_TEXT && embeds == false
        if (isLoose) return LOOSE_APPEND

        val wrong = misuse(context.task, step)
            ?: ChangeMisuse.emptyNote(task = context.task, step = step, words = words)

        return wrong?.takeIf { context.work.warn(about = "$name misuse") }
    }

    // Whether the text added writes the place the request names, its heading: "agenda: go over the inspector panel" is
    // read as a task, and its line, refused under "## Agenda", was then added loose (held-out 20, 2026-12-16).
    private fun isUnderPlace(step: PlannedStep, context: ToolContext): Boolean {
        val place = TextFolder.fold(text = context.reading?.place.orEmpty()).trim()
        val text = TextFolder.fold(text = step[ActionField.TEXT].orEmpty())

        return kind == ActionKind.APPEND_TEXT &&
            place.isNotEmpty() &&
            text.lines().any { it.startsWith(prefix = "#") && it.trim('#', ' ', ':') == place }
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

    // A new note that takes the text the task gives ([PastedText]): appended again, the E4B wrote it twice.
    private fun pastedOf(context: ToolContext): String {
        val isPasted =
            kind == ActionKind.CREATE_NOTE && PastedText.of(request = context.task) != null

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

        val named = places.joinToString(separator = " and ")
        val after = if (kind in AsWritten.PLACED) PLACED_NOTE else NAMED_NOTE
        return " Left out, as the task does not name it: $named.$after"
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
            .map { ShownText.of(text = it, max = TARGET_CHARS) }

        return (listOf(step.kind.written) + step.notes + fields).joinToString(separator = ", ")
    }

    // A chart's steps and arrows, cut to a line, read as lost to the E4B, which wrote them again and again.
    private fun shownOf(field: ActionField, value: String): String {
        val isScript = kind == ActionKind.CREATE_CHART && field == ActionField.TEXT
        if (!isScript) return value
        return ChartShown.of(script = value)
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
        const val PASTED_NOTE =
            " It holds the text the task gives, under its title: add nothing more to it."

        // What a model writes in a field it leaves empty: the field is left out.
        val NONE = setOf("none", "null", "n/a")
        val BARE = setOf(ActionField.TAG, ActionField.PROPERTY, ActionField.VALUE)
    }
}
