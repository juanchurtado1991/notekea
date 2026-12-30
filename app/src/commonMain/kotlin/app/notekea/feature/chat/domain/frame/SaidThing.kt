package app.notekea.feature.chat.domain.frame

import app.notekea.feature.chat.domain.tools.app.DatePhrases
import app.notekea.feature.chat.domain.turn.TurnTask

internal class SaidThing(task: TurnTask, private val reply: FrameCountReply, today: String?) {
    private val condition = "${reply.words} ${reply.which}"
    private val ofDay = partsOf(AskedDays(condition, DatePhrases.spokenIn(task.spoken), today).words)
    private val numbers = FrameWords.numbersOf(condition) - ofDay
    private val words = partsOf(reply.name.ifBlank { if (reply.isPointed) "" else task.own }) - ofDay

    fun isNumberedAs(note: FrameCandidates.Candidate): Boolean {
        val own = FrameGroups.titleOf(note)
        return numbers.all { it in own || isInLine(it, note) }
    }

    fun isNameOf(note: FrameCandidates.Candidate, others: List<FrameCandidates.Candidate>): Boolean {
        val own = FrameGroups.titleOf(note)

        return words.all { word ->
            when {
                word in own -> true
                others.any { it != note && word in FrameGroups.titleOf(it) } -> false
                else -> own.any { reply.same.isSame(word, it) } || isInLine(word, note)
            }
        }
    }

    private fun isInLine(word: String, note: FrameCandidates.Candidate): Boolean =
        reply.isItem && note.body.any { word in FrameWords.everyOf(it) }

    private fun partsOf(text: String): Set<String> = FrameWords.of(text) + FrameWords.numbersOf(text)
}
