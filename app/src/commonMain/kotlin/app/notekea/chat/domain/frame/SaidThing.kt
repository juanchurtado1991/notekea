package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TurnTask

/**
 * The words and the numbers a [reply] says for its thing, asked on [today], and the notes whose names write them. Those
 * that only tell its day are left out, as a name says it by its date. Those of an item inside a note may be of its
 * line, "the dentist at 10:00", so the note's text may write them in place of its name.
 */
internal class SaidThing(task: TurnTask, private val reply: FrameCountReply, today: String?) {
    private val condition = "${reply.words} ${reply.which}"
    private val ofDay = partsOf(AskedDays(condition, today).words)
    private val numbers = FrameWords.numbersOf(condition) - ofDay
    private val words = partsOf(reply.name.ifBlank { if (reply.isPointed) "" else task.own }) - ofDay

    /** Whether [note] writes each number said: "sprint 48" is not Sprint 47, though no other sprint has a note. */
    fun isNumberedAs(note: FrameCandidates.Candidate): Boolean {
        val own = FrameGroups.titleOf(note)
        return numbers.all { it in own || isInLine(it, note) }
    }

    /**
     * Whether [note] writes each word said, as it is or in another form, and none of the [others] writes one more
     * exactly: with Luis open "Luisa" is not him, nor is "the budget" Budgets, open beside Budget.
     */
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
