package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TaskPart
import app.notekea.core.memory.domain.MemoryLine

/** What settles a set of notes a task's words fit alike, all by the code; the person chooses what nothing here does. */
internal object FrameSettlers {
    /**
     * The one note of [group] the task means and what settled it; else its rivals, for the person to choose; none when
     * it holds no two things of one kind.
     */
    fun meantOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        val named = group.singleOrNull() ?: chosenOf(task, group) ?: FrameGroups.settledOf(task, group)
        if (named != null) return listOf(named) to FrameReason.NAMES

        val remembered = FrameMemory.settledOf(task, group, memory)
        if (remembered != null) return listOf(remembered) to FrameReason.MEMORY

        val rivals = FrameGroups.rivalsOf(group)
        val talked = rivals.filter { it.isTalkedAbout }

        return if (talked.size == 1) talked to FrameReason.TALKED else rivals to FrameReason.NONE
    }

    // The one the person chose when asked which, by the option they clicked.
    private fun chosenOf(task: String, group: List<FrameCandidates.Candidate>): FrameCandidates.Candidate? {
        val answers = TaskPart.answersIn(task)
        return group.firstOrNull { FrameCandidates.optionOf(it) in answers }
    }
}
