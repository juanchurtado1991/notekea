package app.notekea.chat.domain.loop.frame

import app.notekea.core.memory.domain.MemoryLine

/**
 * The steps that settle a set of notes a task's words fit alike, in the order they are tried; the first that names
 * one note settles it (`docs/agent-frame.md`). All are the code's: the model is asked only when none settles it.
 */
internal object FrameSettlers {
    /** A step of [ORDER]: the [reason] it gives, and the one note of a set it settles, or null. */
    class Settler(
        val reason: FrameReason,
        val settle: (
            task: String,
            group: List<FrameCandidates.Candidate>,
            memory: List<MemoryLine>
        ) -> FrameCandidates.Candidate?
    )

    val ORDER = listOf(
        // A word of one note's name the task writes: "Laura Castro's email".
        Settler(reason = FrameReason.NAMES) { task, group, _ ->
            FrameGroups.settledOf(task, group)
        },
        // A line of the memory that names one: "Laura" is [[Laura Castro]].
        Settler(reason = FrameReason.MEMORY) { task, group, memory ->
            FrameMemory.settledOf(task, group, memory)
        },
        // The one note that writes a full name the task writes: "Isabella Cruz … the gradebook".
        Settler(reason = FrameReason.WORDS) { task, group, _ ->
            FrameGroups.fullNamedOf(task, group)
        }
    )

    /** The note of [group] the first step of [ORDER] settles, with its reason; null when none does. */
    fun settledOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): Pair<FrameCandidates.Candidate, FrameReason>? = ORDER.firstNotNullOfOrNull { step ->
        step.settle(task, group, memory)?.let {
            it to step.reason
        }
    }
}
