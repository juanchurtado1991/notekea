package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.work.Told

/**
 * The notes a change names against those the task means: several where its frame means one, held once, or one of a name
 * others share with nothing that says which.
 */
internal object MeantNotes {
    /** What [tool] says instead of adding [step], else null. */
    fun heldOf(step: PlannedStep, context: ToolContext, tool: String): Refusal? {
        val frame = context.frame?.takeUnless { it.isSeveral }
        return frame?.let { manyOf(step, it, context, tool) } ?: sharedOf(step, context, tool)
    }

    // Several notes named where the task means one. A new note's notes are what it is written from, not what it
    // changes: "the garden" may take two.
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

        return Refusal(
            "$tool: not added yet. The task says $one, and this names ${step.notes.size} notes. $next"
        )
    }

    // A note of a name others share that nothing said is the one meant ([Namesakes]): never added. Those a new note is
    // written from are not changed: told once, where the task means one.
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
