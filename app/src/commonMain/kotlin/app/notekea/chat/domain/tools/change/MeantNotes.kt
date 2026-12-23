package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameGroups
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.work.Told
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * The notes a change names against those the task's frame means: several where it means one, or one of a name others
 * share with nothing that says which. Held once each; with no frame, nothing is.
 */
internal object MeantNotes {
    /** What [tool] says instead of adding [step], else null. */
    fun heldOf(step: PlannedStep, context: ToolContext, tool: String): Refusal? {
        val frame = context.frame?.takeUnless { it.isSeveral } ?: return null
        return manyOf(step, frame, context, tool) ?: sharedOf(step, frame, context, tool)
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

        val next = frame.meant?.let { "The task means ${it.bare()}: call $tool again with only that note." } ?: open

        return Refusal(
            "$tool: not added yet. The task says $one, and this names ${step.notes.size} notes. $next",
            isAsking = frame.meant == null
        )
    }

    // Notes named by a name others share (Home/Budget 2026, Work/Budget 2026), their folders not in the task.
    private fun sharedOf(
        step: PlannedStep,
        frame: TaskFrame,
        context: ToolContext,
        tool: String
    ): Refusal? {
        val shared = ChangeChecks.namedOf(step).mapNotNull { named ->
            val name = RelativePath(named).nameWithoutExtension
            val paths = context.sharing(name)
            val isSaid = frame.notes.count { it.bare() in paths } == 1 || isToldApart(named, paths, context)

            if (paths.isEmpty() || isSaid) {
                null
            } else {
                "${paths.size} notes are named \"$name\": ${paths.joinToString()}."
            }
        }

        val isHeld = shared.isNotEmpty() && context.work.told.add(Told.SHARED_NAME, tool)
        if (!isHeld) return null

        return Refusal(
            "$tool: not added yet. ${shared.joinToString(" ")} If the task does not say which, ask_user with " +
                "them as the options; if it does, call $tool again.",
            isAsking = true
        )
    }

    // Whether [named] is the one of [paths] the task's words tell apart, as the frame tells a set's notes: "in the
    // lab budget", Lab/Budget.
    private fun isToldApart(named: String, paths: List<String>, context: ToolContext): Boolean {
        val group = context
            .notes
            .filter { it.file.path.bare() in paths }
            .map { note ->
                val called = listOfNotNull(note.metadata.title) + note.metadata.aliases

                FrameCandidates.Candidate(
                    note.file.path,
                    "",
                    emptyList(),
                    title = called.joinToString(" ")
                )
            }

        val told = FrameGroups.settledOf(context.task.text, group) ?: return false
        return nameKeyOf(told.path.bare()) == nameKeyOf(RelativePath.withoutMarkdownExtension(named))
    }
}
