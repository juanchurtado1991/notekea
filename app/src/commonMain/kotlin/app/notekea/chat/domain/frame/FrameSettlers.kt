package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLine

/** What settles a set of notes a task's words fit alike, all by the code; the person chooses what nothing here does. */
internal object FrameSettlers {
    /**
     * The one note of [group] the task means and what settled it; else its rivals, for the person to choose; none when
     * it holds things of several kinds, or its one note is of another day than the task tells. The note the chat is on
     * is no answer to a task that tells its thing from another by something else ([FrameCountReply.which]: "the other
     * budget", "the one from the chess club"), nor to one whose other words name another ([hintedOf]).
     */
    fun meantOf(
        task: TurnTask,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        reply: FrameCountReply,
        today: String?
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        // The day the thing is told by, "yesterday's meeting", comes before any other word.
        val days = AskedDays("${reply.words} ${reply.which}", today)
        if (isOfNone(days, group)) return FrameGroups.rivalsOf(group) to FrameReason.NONE

        val dated = group.filter { days.isWrittenIn(it.path.nameWithoutExtension) }.ifEmpty { group }
        val named = dated.singleOrNull() ?: namedOf(task, dated, reply)
        if (named != null) return listOf(named) to FrameReason.NAMES

        val remembered = FrameMemory.settledOf(task.own, dated, memory)
        if (remembered != null) return listOf(remembered) to FrameReason.MEMORY

        val rivals = FrameGroups.rivalsOf(dated)

        val talked = rivals.filter { it.isTalkedAbout && reply.which.isBlank() }.singleOrNull()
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
        return reply.which.isBlank() && said.isNotEmpty() && said.all { FrameWords.holds(before, it) }
    }

    /**
     * The one of [group] the rest of the request names, not the words for its thing: "add the work laptop to the
     * budget" writes the word of Work/Budget and may not mean it, so it is no more than a hint; none against a day
     * said. A line to change names it too: "Lena got 76 in the gradebook" is of the one gradebook that writes Lena.
     */
    fun hintedOf(
        task: TurnTask,
        reply: FrameCountReply,
        group: List<FrameCandidates.Candidate>,
        today: String?
    ): FrameCandidates.Candidate? {
        val isLine = reply.isItem && reply.isChange
        val named = FrameGroups.settledOf(if (isToldApart(task, reply)) task.newest.own else task.own, group)
        val hinted = named ?: if (isLine) writingOf(task.newest.own, group) else null
        return hinted.takeUnless { isOfNone(AskedDays("${reply.words} ${reply.which}", today), group) }
    }

    // The one of [group] whose lines alone write the names [said] writes; none when two of them each write one.
    private fun writingOf(said: String, group: List<FrameCandidates.Candidate>): FrameCandidates.Candidate? {
        val written = group.associateWith { note -> note.entries.flatMap { FrameWords.of(it.line) }.toSet() }
        val names = FrameWords.namesOf(said).filter { name -> name.any { it.isLetter() } }

        return names
            .mapNotNull { name -> written.filterValues { FrameWords.holds(it, name) }.keys.singleOrNull() }
            .distinct()
            .singleOrNull()
    }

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

        return FrameGroups.settledOf((told + task.newest.typedReplies).joinToString(" "), group)
    }

    // Whether the newest message says what tells its thing from another of its kind.
    private fun isToldApart(task: TurnTask, reply: FrameCountReply): Boolean =
        reply.which.isNotBlank() && task.newest.own.contains(reply.which, true)
}
