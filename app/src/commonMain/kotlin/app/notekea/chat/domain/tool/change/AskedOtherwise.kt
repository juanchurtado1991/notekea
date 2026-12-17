package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.loop.route.AskedChange.ADD_TASK
import app.notekea.chat.domain.loop.route.AskedChange.ADD_TEXT
import app.notekea.chat.domain.loop.route.AskedChange.EDIT_TEXT
import app.notekea.chat.domain.loop.route.AskedChange.FINISH_TASK
import app.notekea.chat.domain.loop.route.AskedChange.NEW_NOTE
import app.notekea.chat.domain.loop.route.AskedChange.PROPERTY
import app.notekea.chat.domain.loop.route.AskedChange.TAG
import app.notekea.chat.domain.plan.ActionKind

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

    // The calls for the changes those kinds are taken for.
    private val CALLS = mapOf(
        ADD_TASK to "add_task adds a task",
        TAG to "add_tag adds a tag",
        PROPERTY to "set_property sets a property"
    )

    /**
     * What the model is told when a call of [kind] answers none of the changes [asked], else null. One the card still
     * [waiting] holds goes on the card that replaces it (`WaitingChanges`); one of a card already done is not asked
     * again by "and tag it travel".
     */
    fun of(
        kind: ActionKind,
        asked: Set<AskedChange>,
        waiting: Set<ActionKind> = emptySet()
    ): String? {
        if (kind in waiting) return null

        val answers = ANSWERS[kind] ?: return null
        val isAnswer = asked.isEmpty() || asked.any { it in answers }
        if (isAnswer) return null

        // A task no one asked for leaves nothing else to call: told of add_tag, the 12B went on tagging and ran out
        // of steps, where told to propose it ended (pool 10, 2026-12-16).
        if (kind == ActionKind.ADD_TASK) return TASK_UNASKED

        val calls = asked.mapNotNull {
            CALLS[it]
        }

        // Text, a property or a task done may be part of a change with no call of its own here.
        if (calls.isEmpty()) return null

        return "The task does not ask for that. ${calls.joinToString()}. When the proposal holds what the task asks, " +
            "call propose now."
    }

    private const val TASK_UNASKED =
        "The task asks for no task, and nothing it does not ask for is added. When the " +
            "proposal holds what the task asks, call propose now."
}
