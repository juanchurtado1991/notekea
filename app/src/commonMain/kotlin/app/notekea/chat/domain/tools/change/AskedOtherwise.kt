package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.ChangeQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.AskedChange.ADD_TASK
import app.notekea.chat.domain.understand.AskedChange.ADD_TEXT
import app.notekea.chat.domain.understand.AskedChange.DELETE
import app.notekea.chat.domain.understand.AskedChange.EDIT_TEXT
import app.notekea.chat.domain.understand.AskedChange.FINISH_TASK
import app.notekea.chat.domain.understand.AskedChange.LINK
import app.notekea.chat.domain.understand.AskedChange.MOVE
import app.notekea.chat.domain.understand.AskedChange.NEW_NOTE
import app.notekea.chat.domain.understand.AskedChange.PROPERTY
import app.notekea.chat.domain.understand.AskedChange.RENAME
import app.notekea.chat.domain.understand.AskedChange.TAG
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.TextFolder

/**
 * A change that is not what the request asks, by what its reading says it does (`Asked`): a task added where a tag is
 * asked, a property set where a note is tagged. Nothing is said when the reading names no change.
 */
internal object AskedOtherwise {
    // The changes asked that a call of each kind answers: a task is written as text as often, and a line as a task.
    private val WRITING = setOf(NEW_NOTE, ADD_TEXT, EDIT_TEXT)

    private val ANSWERS = mapOf(
        ActionKind.ADD_TASK to WRITING + ADD_TASK,
        ActionKind.APPEND_TEXT to WRITING,
        ActionKind.COMPLETE_TASK to setOf(FINISH_TASK, EDIT_TEXT),
        ActionKind.SET_PROPERTY to setOf(PROPERTY, FINISH_TASK, EDIT_TEXT)
    )

    // Those of the kinds only a change already made as asked leaves nothing for.
    private val BESIDE = ANSWERS + mapOf(
        ActionKind.ADD_TAG to setOf(TAG, PROPERTY),
        ActionKind.LINK_NOTES to setOf(LINK, ADD_TEXT, EDIT_TEXT),
        ActionKind.MOVE to setOf(MOVE),
        ActionKind.RENAME to setOf(RENAME, EDIT_TEXT),
        ActionKind.TRASH to setOf(DELETE)
    )

    // The calls for the changes those kinds are taken for.
    private val CALLS = mapOf(
        ADD_TASK to "add_task adds a task",
        TAG to "add_tag adds a tag",
        PROPERTY to "set_property sets a property"
    )

    /**
     * What the model is told when [step] is not the change asked, else null: a task each time it is tried, and any
     * other once the proposal holds what is asked; before that, once.
     */
    suspend fun heldOf(step: PlannedStep, context: ToolContext): String? {
        val kind = step.kind

        // What a message before asked and was never done is asked still: "add pack the bags to Trip" that found no such
        // note, then "it is Lisbon trip, and tag it travel".
        val asked = context
            .reading
            ?.let {
                it.changes + it.earlier
            }
            .orEmpty()

        // One the card still waiting holds goes on the card that replaces it (`WaitingChanges`); one of a card already
        // done is not asked again by "and tag it travel".
        val isKept = kind in context.waiting || isUnderPlace(step = step, context = context)
        if (isKept) return null

        val made = context.work.changes.map { it.kind }.toSet()
        val beside = besideOf(kind = kind, asked = asked, made = made)

        if (beside != null) {
            return beside.takeIf {
                !isSaid(kind = kind, context = context)
            }
        }

        return of(kind = kind, asked = asked)?.takeIf {
            kind == ActionKind.ADD_TASK || context.work.warn(about = "${kind.written} otherwise")
        }
    }

    // Whether the newest message's words ask for a change of [kind], asked on its own before it is refused each time:
    // its reading may have left it out. Words no one could read hold nothing back.
    private suspend fun isSaid(kind: ActionKind, context: ToolContext): Boolean {
        val question = ChangeQuestions.of(kind = kind) ?: return false
        val newest = context.task.substringAfterLast(delimiter = PastedText.GOES_ON)

        return context.wordsFor(
            question = question,
            text = PastedText.wordsOf(request = newest)
        ) != ""
    }

    // Whether the text added writes the place the request names, its heading: "agenda: go over the inspector panel" is
    // read as a task, and its line, refused under "## Agenda", must not then be added loose.
    private fun isUnderPlace(step: PlannedStep, context: ToolContext): Boolean {
        val place = TextFolder.fold(text = context.reading?.place.orEmpty()).trim()
        val text = TextFolder.fold(text = step[ActionField.TEXT].orEmpty())

        return step.kind == ActionKind.APPEND_TEXT &&
            place.isNotEmpty() &&
            text.lines().any { line ->
                val marks = LineMarks.of(line = line)
                marks.isSectionHeading && marks.headingTitle.trim(' ', ':') == place
            }
    }

    /** What the model is told when a call of [kind] answers none of the changes [asked], else null. */
    fun of(kind: ActionKind, asked: Set<AskedChange>): String? {
        val answers = ANSWERS[kind] ?: return null
        val isAnswer = asked.isEmpty() || asked.any { it in answers }
        if (isAnswer) return null

        // A task no one asked for leaves nothing else to call: told of add_tag, a model goes on tagging and runs out
        // of steps, where told to propose it ends.
        if (kind == ActionKind.ADD_TASK) return TASK_UNASKED

        val calls = asked.mapNotNull {
            CALLS[it]
        }

        // Text, a property or a task done may be part of a change with no call of its own here.
        if (calls.isEmpty()) return null

        return "The task does not ask for that. ${calls.joinToString()}. When the proposal holds what the task asks, " +
            "call propose now."
    }

    /**
     * What the model is told, each time, when the proposal holds a change [asked] among those [made] and one of [kind]
     * answers none: "añade la tarea: buscar vuelos" given its task, then a tag for its note.
     */
    fun besideOf(kind: ActionKind, asked: Set<AskedChange>, made: Set<ActionKind>): String? {
        val answers = BESIDE[kind] ?: return null
        val isAnswer = asked.isEmpty() || asked.any { it in answers }

        val isMade = made.any { other ->
            BESIDE[other].orEmpty().any {
                it in asked
            }
        }

        if (!isMade || isAnswer) return null

        val isWhole = asked.all { change ->
            made.any {
                change in BESIDE[it].orEmpty()
            }
        }

        return if (isWhole) BESIDE_UNASKED else REST_ASKED
    }

    private const val BESIDE_UNASKED =
        "The proposal holds what the task asks, and nothing it does not ask for is added. Call propose now."

    private const val REST_ASKED =
        "The task does not ask for that, and nothing it does not ask for is added. If something it " +
            "asks is not in the proposal yet, add that; else call propose now."

    private const val TASK_UNASKED =
        "The task asks for no task, and nothing it does not ask for is added. When the " +
            "proposal holds what the task asks, call propose now."
}
