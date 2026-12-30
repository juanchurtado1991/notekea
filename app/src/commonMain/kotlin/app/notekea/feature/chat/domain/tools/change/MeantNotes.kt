package app.notekea.feature.chat.domain.tools.change

import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.work.Told

internal object MeantNotes {
    fun heldOf(step: PlannedStep, context: ToolContext, tool: String): Refusal? {
        val frame = context.frame?.takeUnless { it.isSeveral }
        return frame?.let { manyOf(step, it, context, tool) } ?: sharedOf(step, context, tool)
    }

    private fun manyOf(
        step: PlannedStep,
        frame: TaskFrame,
        context: ToolContext,
        tool: String
    ): Refusal? {
        val isMany = frame.count == FrameCount.ONE && FolderWhole.isSeveral(step, context)
        val isWarned = isMany && context.work.told.add(Told.SEVERAL_NOTES, tool)
        if (!isWarned) return null

        val one = frame
            .words
            ?.takeIf { it.isNotBlank() }
            ?.let { "\"$it\", one" } ?: "one note"

        val open = "If the task means one of them and does not say which, ask_user with them as the options; if it " +
            "means them all, call $tool again."

        val next = frame.meant
            ?.takeUnless { frame.isGuessed }
            ?.let { "The task means ${it.bare()}: call $tool again with only that note." }
            ?: open

        return Refusal("$tool: not added yet. The task says $one, and this names ${step.notes.size} notes. $next")
    }

    private fun sharedOf(step: PlannedStep, context: ToolContext, tool: String): Refusal? {
        val target = step[ActionField.TARGET].takeIf { step.kind == ActionKind.LINK_NOTES }
        val named = ChangeChecks.namedOf(step) + listOfNotNull(target)
        val doubts = named.mapNotNull { Namesakes.doubtOf(it, named, context) }
        if (doubts.isEmpty()) return null

        val isSource = step.kind == ActionKind.WRITE_FROM_NOTES
        val isPassed = isSource && (context.frame?.isSeveral != false || !context.work.told.add(Told.SHARED_NAME, tool))
        if (isPassed) return null

        val shared = doubts.joinToString(" ") { doubt ->
            val meant = doubt.meant.joinToString { it.bare() }
            val told = if (meant.isEmpty()) "" else " The task means $meant."
            "${doubt.group.size} notes are named \"${doubt.name}\": ${doubt.group.joinToString { it.bare() }}.$told"
        }

        val isAskedEnough = doubts.any { it.meant.isEmpty() && Namesakes.isAskedEnough(it.group, context) }

        val next = when {
            isAskedEnough -> "The person was asked which and named none: change none of them, ask no more, and say so."
            doubts.all { it.meant.isNotEmpty() } -> "Name the one the task means."
            else -> "Name the one the task means, or ask_user with them as the options."
        }

        return Refusal("$tool: not added yet. $shared $next")
    }
}
