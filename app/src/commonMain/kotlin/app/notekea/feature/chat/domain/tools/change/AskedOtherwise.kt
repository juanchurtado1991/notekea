package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.model.ChangeQuestions
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.understand.AskedChange
import app.notekea.feature.chat.domain.understand.AskedChange.ADD_TASK
import app.notekea.feature.chat.domain.understand.AskedChange.ADD_TEXT
import app.notekea.feature.chat.domain.understand.AskedChange.DELETE
import app.notekea.feature.chat.domain.understand.AskedChange.EDIT_TEXT
import app.notekea.feature.chat.domain.understand.AskedChange.FINISH_TASK
import app.notekea.feature.chat.domain.understand.AskedChange.LINK
import app.notekea.feature.chat.domain.understand.AskedChange.MOVE
import app.notekea.feature.chat.domain.understand.AskedChange.NEW_NOTE
import app.notekea.feature.chat.domain.understand.AskedChange.PROPERTY
import app.notekea.feature.chat.domain.understand.AskedChange.REMINDER
import app.notekea.feature.chat.domain.understand.AskedChange.RENAME
import app.notekea.feature.chat.domain.understand.AskedChange.TAG

internal object AskedOtherwise {
    private val WRITING = setOf(NEW_NOTE, ADD_TEXT, EDIT_TEXT)

    private val ANSWERS = mapOf(
        ActionKind.ADD_TASK to WRITING + ADD_TASK + REMINDER,
        ActionKind.APPEND_TEXT to WRITING,
        ActionKind.COMPLETE_TASK to setOf(FINISH_TASK, EDIT_TEXT),
        ActionKind.SET_PROPERTY to setOf(PROPERTY, FINISH_TASK, EDIT_TEXT)
    )

    private val BESIDE = ANSWERS + mapOf(
        ActionKind.ADD_TAG to setOf(TAG, PROPERTY),
        ActionKind.LINK_NOTES to setOf(LINK, ADD_TEXT, EDIT_TEXT),
        ActionKind.MOVE to setOf(MOVE),
        ActionKind.RENAME to setOf(RENAME, EDIT_TEXT),
        ActionKind.TRASH to setOf(DELETE)
    )

    private val CALLS = mapOf(
        ADD_TASK to "add_task adds a task",
        REMINDER to "add_task adds a task",
        TAG to "add_tag adds a tag",
        PROPERTY to "set_property sets a property"
    )

    suspend fun heldOf(step: PlannedStep, context: ToolContext): String? {
        val kind = step.kind

        val asked = context
            .reading
            ?.let {
                it.changes + it.earlier
            }.orEmpty()

        val isKept = context.waiting.any { it.kind == kind } || isUnderPlace(step, context)
        if (isKept) return null

        val made = context.work.changes
            .map { it.kind }
            .toSet()
        val beside = besideOf(kind, asked, made)

        if (beside != null) {
            return beside.takeIf {
                !isSaid(kind, context)
            }
        }

        return of(kind, asked)?.takeIf {
            if (kind == ActionKind.ADD_TASK) {
                !isSaid(kind, context)
            } else {
                context.work.told.add(Told.ASKED_OTHERWISE, kind.written)
            }
        }
    }

    private suspend fun isSaid(kind: ActionKind, context: ToolContext): Boolean {
        val question = ChangeQuestions.of(kind) ?: return false

        return context.wordsFor(question = question, text = context.task.newest.words) != ""
    }

    private fun isUnderPlace(step: PlannedStep, context: ToolContext): Boolean {
        val place = TextFolder.fold(context.reading?.place.orEmpty()).trim()
        val text = TextFolder.fold(step[ActionField.TEXT].orEmpty())

        return step.kind == ActionKind.APPEND_TEXT &&
            place.isNotEmpty() &&
            text.lines().any { line ->
                val marks = LineMarks.of(line)
                marks.isSectionHeading && marks.headingTitle.trim(' ', ':') == place
            }
    }

    fun of(kind: ActionKind, asked: Set<AskedChange>): String? {
        val answers = ANSWERS[kind] ?: return null
        val isAnswer = asked.isEmpty() || asked.any { it in answers }
        if (isAnswer) return null

        // Told of add_tag, a model keeps tagging until out of steps; told to propose, it ends.
        if (kind == ActionKind.ADD_TASK) return TASK_UNASKED

        val calls = asked.mapNotNull {
            CALLS[it]
        }

        if (calls.isEmpty()) return null

        return "The task does not ask for that. ${calls.joinToString()}. When the proposal holds what the task asks, " +
            "call propose now."
    }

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

    private const val TASK_UNASKED = "The task asks for no task, and nothing it does not ask for is added. When the " +
        "proposal holds what the task asks, call propose now."
}
