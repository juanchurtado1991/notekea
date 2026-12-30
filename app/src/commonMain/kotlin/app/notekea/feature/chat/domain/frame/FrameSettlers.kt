package app.notekea.feature.chat.domain.frame

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.feature.chat.domain.tools.app.DatePhrases
import app.notekea.feature.chat.domain.turn.TurnTask

internal object FrameSettlers {
    fun settledByCode(
        task: TurnTask,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        reply: FrameCountReply,
        today: String?
    ): Pair<List<FrameCandidates.Candidate>, FrameReason> {
        val days = daysOf(task, reply, today)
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

    fun isOfEarlier(task: TurnTask, reply: FrameCountReply): Boolean {
        val earlier = task.earlier ?: return false
        val before = FrameWords.everyOf(earlier.own + earlier.choices.joinToString("") { "\n${it.answer}" })
        val said = FrameWords.everyOf(reply.words)
        return reply.which.isBlank() && said.isNotEmpty() && said.all { it in before }
    }

    fun rememberedOf(
        task: TurnTask,
        reply: FrameCountReply,
        group: List<FrameCandidates.Candidate>,
        memory: List<MemoryLine>,
        today: String?
    ): List<Pair<String, FrameCandidates.Candidate>> {
        val isToldApart = reply.which.isNotBlank() || isOfNone(daysOf(task, reply.words, today), group)
        if (isToldApart) return emptyList()

        return FrameMemory.namedOf(group, memory).filter { (name, _) ->
            FrameWords.tellingOf(name).any { MemoryLines.says(task.own, it) }
        }
    }

    fun hintedOf(
        task: TurnTask,
        reply: FrameCountReply,
        group: List<FrameCandidates.Candidate>,
        today: String?
    ): FrameCandidates.Candidate? {
        if (isOfNone(daysOf(task, reply, today), group)) return null
        return FrameGroups.oneNamedBy(if (isToldApart(task, reply)) task.newest.own else task.own, group, reply.same)
    }

    private fun daysOf(task: TurnTask, reply: FrameCountReply, today: String?): AskedDays =
        daysOf(task, "${reply.words} ${reply.which}", today)

    private fun daysOf(task: TurnTask, said: String, today: String?): AskedDays =
        AskedDays(said, DatePhrases.spokenIn(task.spoken), today)

    private fun isOfNone(days: AskedDays, group: List<FrameCandidates.Candidate>): Boolean =
        days.isOfNone(group.map { it.path.nameWithoutExtension })

    private fun namedOf(
        task: TurnTask,
        group: List<FrameCandidates.Candidate>,
        reply: FrameCountReply
    ): FrameCandidates.Candidate? {
        val told = listOf(reply.words, reply.which)
            .filter { !isToldApart(task, reply) || task.newest.own.contains(it, true) }

        return FrameGroups.oneNamedBy((told + task.newest.typedReplies).joinToString(" "), group, reply.same)
    }

    private fun isToldApart(task: TurnTask, reply: FrameCountReply): Boolean =
        reply.which.isNotBlank() && task.newest.own.contains(reply.which, true)
}
