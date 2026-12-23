package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TaskPart
import app.notekea.core.memory.domain.MemoryLine

/** What settles a set of notes a task's words fit alike, all by the code; the person chooses what nothing here does. */
internal object FrameSettlers {
    /**
     * The one note of [group] the task means and what settled it; else its rivals, for the person to choose; none when
     * it holds no two things of one kind. The note the chat is on is no answer to a task that tells its thing from
     * another by something else ([FrameCountReply.which]: "the other budget", "the one from the chess club").
     */
    fun meantOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        reply: FrameCountReply
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        val named = group.singleOrNull() ?: namedOf(task, group, reply)
        if (named != null) return listOf(named) to FrameReason.NAMES

        val remembered = FrameMemory.settledOf(task, group, memory)
        if (remembered != null) return listOf(remembered) to FrameReason.MEMORY

        val rivals = FrameGroups.rivalsOf(group)
        val talked = rivals.filter { it.isTalkedAbout && reply.which.isBlank() }

        return if (talked.size == 1) talked to FrameReason.TALKED else rivals to FrameReason.NONE
    }

    // The one of [group] named by the words the newest message says the thing by, else by the task's. Not by an earlier
    // message's when the newest tells its thing from another: "and the other budget?" after Home/Budget is not Home's.
    private fun namedOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        reply: FrameCountReply
    ): FrameCandidates.Candidate? {
        val newest = TaskPart.newestIn(task)
        val told = listOf(reply.words, reply.which).filter { it.isNotBlank() && newest.contains(it, true) }
        val said = if (reply.which in told) newest else task

        return FrameGroups.settledOf(told.joinToString(" "), group)
            ?: FrameGroups.settledOf(withoutLines(said, group), group)
    }

    // [task] without the lines of a note the person chose: "Laptop for work" is no word for Work/Budget.
    private fun withoutLines(task: String, group: List<FrameCandidates.Candidate>): String = TaskPart
        .answersIn(task)
        .filter { answer -> group.any { answer in it.entries } }
        .fold(task) { said, line -> said.replace(line, "") }
}
