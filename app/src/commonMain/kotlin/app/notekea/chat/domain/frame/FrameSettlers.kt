package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines

/** What settles a set of notes a task's words fit alike, all by the code; the person chooses what nothing here does. */
internal object FrameSettlers {
    /**
     * The one note of [group] the task means and what settled it; else its rivals, for the person to choose; none when
     * it holds things of several kinds, or its one note is of another day than the task tells. The note the chat is on
     * is no answer to a task that tells its thing from another by something else ([FrameCountReply.which]: "the other
     * budget", "the one from the chess club"), nor to one whose other words name another ([hintedOf]), nor when
     * its name does not write the words said, or another's writes one more exactly ([SaidThing.isNameOf]).
     */
    fun settledByCode(
        task: TurnTask,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        reply: FrameCountReply,
        today: String?
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        // The day comes before any other word.
        val days = daysOf(reply, today)
        if (isOfNone(days, group)) return FrameGroups.rivalsOf(group) to FrameReason.NONE

        val dated = group.filter { days.isWrittenIn(it.path.nameWithoutExtension) }.ifEmpty { group }
        val said = SaidThing(task, reply, today)
        val named = (dated.singleOrNull() ?: namedOf(task, dated, reply))?.takeIf(said::isNumberedAs)
        if (named != null) return listOf(named) to FrameReason.NAMES

        val remembered = FrameMemory.oneRememberedIn(task.own, dated, memory)
        if (remembered != null) return listOf(remembered) to FrameReason.MEMORY

        val rivals = FrameGroups.rivalsOf(dated)

        val talked = rivals
            .filter { it.isTalkedAbout && reply.which.isBlank() }
            .singleOrNull()
            ?.takeIf { said.isNameOf(it, group) }

        val hinted = hintedOf(task, reply, rivals, today)

        return when {
            talked != null && (hinted == null || hinted == talked) -> listOf(talked) to FrameReason.TALKED
            rivals.size < dated.size -> emptyList<FrameCandidates.Candidate>() to FrameReason.PICK
            else -> rivals to FrameReason.NONE
        }
    }

    /**
     * Whether what the person chose for an earlier message of [task] is what its newest means too ("better on
     * Saturday"): it says its thing by the words of the earlier ones and their answers alone, however short, and tells
     * it from no other.
     */
    fun isOfEarlier(task: TurnTask, reply: FrameCountReply): Boolean {
        val earlier = task.earlier ?: return false
        val before = FrameWords.everyOf(earlier.own + earlier.choices.joinToString("") { "\n${it.answer}" })
        val said = FrameWords.everyOf(reply.words)
        return reply.which.isBlank() && said.isNotEmpty() && said.all { it in before }
    }

    /**
     * The names the [memory] gives notes of [group] the [task] may say with other small words, as it writes a word of
     * each itself; none of a task that tells its thing by something else, as for the note the chat is on.
     */
    fun rememberedOf(
        task: TurnTask,
        reply: FrameCountReply,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): List<Pair<String, FrameCandidates.Candidate>> {
        val isToldApart = reply.which.isNotBlank() || isOfNone(AskedDays(reply.words, today), group)
        if (isToldApart) return emptyList()

        return FrameMemory.namedOf(group, memory).filter { (name, _) ->
            FrameWords.tellingOf(name).any { MemoryLines.says(task.own, it) }
        }
    }

    /**
     * The one of [group] the rest of the request names, not the words for its thing: "add the work laptop to the
     * budget" writes the word of Work/Budget and may not mean it, so it is no more than a hint; none against a day
     * said. What the lines of the notes write names none: it may be there by chance, and the person says which.
     */
    fun hintedOf(
        task: TurnTask,
        reply: FrameCountReply,
        group: List<FrameCandidates.Candidate>,
        today: String?
    ): FrameCandidates.Candidate? {
        if (isOfNone(daysOf(reply, today), group)) return null
        return FrameGroups.oneNamedBy(if (isToldApart(task, reply)) task.newest.own else task.own, group, reply.same)
    }

    // The days the thing is told by, "yesterday's meeting".
    private fun daysOf(reply: FrameCountReply, today: String?) = AskedDays("${reply.words} ${reply.which}", today)

    private fun isOfNone(days: AskedDays, group: List<FrameCandidates.Candidate>): Boolean =
        days.isOfNone(group.map { it.path.nameWithoutExtension })

    // The one of [group] named by the words for the thing, those that answered which one too. Not by an earlier
    // message's when the newest tells its thing from another: "and the other budget?" after Home/Budget is not Home's.
    private fun namedOf(
        task: TurnTask,
        group: List<FrameCandidates.Candidate>,
        reply: FrameCountReply
    ): FrameCandidates.Candidate? {
        val told = listOf(reply.words, reply.which)
            .filter { !isToldApart(task, reply) || task.newest.own.contains(it, true) }

        return FrameGroups.oneNamedBy((told + task.newest.typedReplies).joinToString(" "), group, reply.same)
    }

    // Whether the newest message says what tells its thing from another of its kind.
    private fun isToldApart(task: TurnTask, reply: FrameCountReply): Boolean =
        reply.which.isNotBlank() && task.newest.own.contains(reply.which, true)
}
