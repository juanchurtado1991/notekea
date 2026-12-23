package app.notekea.chat.domain.frame

import app.notekea.core.memory.domain.MemoryLine

/** What settles a set of notes a task's words fit alike, all by the code; the person chooses what nothing here does. */
internal object FrameSettlers {
    /**
     * The one note of [group] the task means and what settled it; else its rivals, for the person to choose; none when
     * it holds no two things of one kind. The note the chat is on is no answer to a task that tells its thing from
     * another by something else ([which]: "the other budget", "the one from the chess club").
     */
    fun meantOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        which: String
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        val named = group.singleOrNull() ?: FrameGroups.settledOf(task, group)
        if (named != null) return listOf(named) to FrameReason.NAMES

        val remembered = FrameMemory.settledOf(task, group, memory)
        if (remembered != null) return listOf(remembered) to FrameReason.MEMORY

        val rivals = FrameGroups.rivalsOf(group)
        val talked = rivals.filter { it.isTalkedAbout && which.isBlank() }

        return if (talked.size == 1) talked to FrameReason.TALKED else rivals to FrameReason.NONE
    }
}
