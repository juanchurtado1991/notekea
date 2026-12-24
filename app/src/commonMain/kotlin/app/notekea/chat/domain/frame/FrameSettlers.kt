package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TaskPart
import app.notekea.core.memory.domain.MemoryLine

/**
 * What settles a set of notes a task's words fit alike, by the code but for a name of the memory said in other words;
 * the person chooses what nothing here does.
 */
internal object FrameSettlers {
    /**
     * The one note of [group] the task means and what settled it; else its rivals, for the person to choose; none when
     * it holds no two things of one kind. The note the chat is on is no answer to a task that tells its thing from
     * another by something else ([FrameCountReply.which]: "the other budget", "the one from the chess club").
     */
    suspend fun meantOf(
        asking: FrameQuestions,
        task: String,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        reply: FrameCountReply,
        today: String?
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        val settled = group.singleOrNull() ?: namedOf(task, group, reply) ?: datedOf(group, reply, today)
        if (settled != null) return listOf(settled) to FrameReason.NAMES

        val remembered = FrameMemory.settledOf(task, group, memory)
        if (remembered != null) return listOf(remembered) to FrameReason.MEMORY

        val rivals = FrameGroups.rivalsOf(group)

        val chosen = if (isOfEarlier(task, reply)) chosenOf(task, rivals) else null
        if (chosen != null) return listOf(chosen) to FrameReason.NAMES

        // Neither the note the chat is on nor a name of the memory answers a task that tells its thing from another.
        val isToldApart = reply.which.isNotBlank()

        val talked = rivals.filter { it.isTalkedAbout && !isToldApart }
        if (talked.size == 1) return talked to FrameReason.TALKED

        val named = if (isToldApart) emptyList() else FrameMemory.namedOf(rivals, memory)
        val meant = asking.namedOf(task, named)
        if (meant != null) return listOf(meant) to FrameReason.MEMORY

        val told = asking.toldOf(saidOf(task, group, reply), rivals)
        return if (told != null) listOf(told) to FrameReason.NAMES else rivals to FrameReason.NONE
    }

    /**
     * Whether what the person chose for an earlier message of [task] is what its newest means too ("better on
     * Saturday"): it says no word for the thing the earlier ones and their answers did not, and tells it from no other.
     */
    fun isOfEarlier(task: String, reply: FrameCountReply): Boolean {
        val earlier = FrameWords.of(TaskPart.earlierIn(task))
        return reply.which.isBlank() && FrameWords.of(reply.words).all { it in earlier }
    }

    // The one of [rivals] the person chose last, asked which.
    private fun chosenOf(
        task: String,
        rivals: List<FrameCandidates.Candidate>
    ): FrameCandidates.Candidate? = TaskPart
        .answersIn(task)
        .asReversed()
        .firstNotNullOfOrNull { answer -> rivals.firstOrNull { FrameCandidates.optionOf(it) == answer } }

    // The one of [group] named by the words the newest message says the thing by, else by the task's.
    private fun namedOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        reply: FrameCountReply
    ): FrameCandidates.Candidate? {
        val newest = TaskPart.newestIn(task)
        val told = listOf(reply.words, reply.which).filter { it.isNotBlank() && newest.contains(it, true) }

        return FrameGroups.settledOf(told.joinToString(" "), group)
            ?: FrameGroups.settledOf(saidOf(task, group, reply), group)
    }

    // What [task] says of its thing. Not an earlier message's words when the newest tells its thing from another: "and
    // the other budget?" after Home/Budget is not Home's.
    private fun saidOf(
        task: String,
        group: List<FrameCandidates.Candidate>,
        reply: FrameCountReply
    ): String {
        val newest = TaskPart.newestIn(task)
        val isOfAnother = reply.which.isNotBlank() && newest.contains(reply.which, true)
        return withoutLines(if (isOfAnother) newest else task, group)
    }

    // The one of [group] whose name writes the day the thing is told by: "yesterday's meeting".
    private fun datedOf(
        group: List<FrameCandidates.Candidate>,
        reply: FrameCountReply,
        today: String?
    ): FrameCandidates.Candidate? {
        val days = AskedDays("${reply.words} ${reply.which}", today)
        return group.filter { days.isWrittenIn(it.path.nameWithoutExtension) }.singleOrNull()
    }

    // [task] without the lines of a note the person chose: "Laptop for work" is no word for Work/Budget.
    private fun withoutLines(task: String, group: List<FrameCandidates.Candidate>): String = TaskPart
        .answersIn(task)
        .filter { answer -> group.any { answer in it.entries } }
        .fold(task) { said, line -> said.replace(line, "") }
}
