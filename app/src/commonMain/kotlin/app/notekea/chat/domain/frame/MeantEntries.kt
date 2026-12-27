package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.domain.markdown.LineMarks

/**
 * The entries of the note a request means that it could be about. The first of these that holds:
 *
 * 1. The one the person chose for it.
 * 2. For a change of an item, the one chosen for an earlier message, with the lines the newest says more of.
 * 3. The one line that fits, when it writes every word of the thing; else the options answered in words; else the
 *    several that fit; else every one, of two or more. One that fits and is not whole is only the nearest: for "the
 *    dentist's invoice", "- 10:00 dentist" fits alone, and the invoice may be the line "- bill of the 3rd". So the only
 *    entry of a note is not taken for it when it is not whole.
 */
internal class MeantEntries(
    private val task: TurnTask,
    private val reply: FrameCountReply,
    private val note: FrameCandidates.Candidate,
    private val candidates: List<FrameCandidates.Candidate>,
    private val today: String?
) {
    private val newest = task.newest
    private val said = "${reply.words} ${reply.which}"

    fun target(): FrameTarget {
        val chosen = newest.choiceIn(note.path)?.let { LinePlace.now(note.body, it) } ?: answered()
        if (chosen != null) return targetOfChosen(chosen)
        if (!reply.isItem || !reply.isChange) return FrameTarget(note.path)

        val earlier = task.choiceIn(note.path)?.takeIf { FrameSettlers.isOfEarlier(task, reply) }
        val before = earlier?.let { LinePlace.now(note.body, it) }
        if (before != null) return targetGoingOn(before)

        // After a choice only the newest message names another line: the words for the thing are of one changed since.
        return targetSaid(if (earlier == null) said else newest.own)
    }

    private fun targetOfChosen(chosen: FrameEntry): FrameTarget =
        FrameTarget(note.path, listOf(chosen), lines = linesBy(said, setOf(chosen)))

    private fun targetGoingOn(before: FrameEntry): FrameTarget {
        // The thing, when the newest message says it. One it does not say is of an earlier message, the line chosen:
        // another line is then named by any word of the newest.
        val lines = linesBy(if (newest.own.contains(reply.words.trim(), true)) said else newest.own, setOf(before))
        return FrameTarget.openOn(note.path, listOf(before) + sayingMoreThan(before, lines), lines, today)
    }

    // Those of [lines] that may write a word of the thing that [before] does not.
    private fun sayingMoreThan(before: FrameEntry, lines: CandidateLines): List<FrameEntry> {
        val said = lines.wordsIn(before).mentioned
        return lines.entries.filterNot { said.containsAll(lines.wordsIn(it).mentioned) }
    }

    private fun targetSaid(words: String): FrameTarget {
        val lines = linesBy((listOf(words) + newest.typedReplies).joinToString(" "))
        val fits = lines.fitting()

        // What was typed in place of one of the lines asked about is of them, in their order: "the second one".
        val offered = newest.typedReply?.let { linesAsked(it).values.toList() }.orEmpty()

        val open = when {
            fits.size == 1 && lines.isWhole(fits.single()) -> fits
            offered.isNotEmpty() -> offered
            fits.size > 1 -> fits
            else -> note.entries.takeIf { it.size > 1 }.orEmpty()
        }

        return FrameTarget.openOn(note.path, open, lines, today)
    }

    private fun linesBy(thing: String, chosen: Set<FrameEntry> = emptySet()): CandidateLines =
        CandidateLines.of(Wording(thing, newest.own), note, candidates, today, chosen)

    // The entry the person answered with as it was offered, when the model asked and not the code.
    private fun answered(): FrameEntry? = newest.after
        .filterIsInstance<TaskPart.Answered>()
        .filter { it.chosen == null }
        .firstNotNullOfOrNull { linesAsked(it)[it.answer] }

    // The lines the model's question offered, by its options that write one as the note does; none unless two are:
    // "To what?" offers no line, though the note writes one of its options.
    private fun linesAsked(asked: TaskPart.Answered): Map<String, FrameEntry> {
        val inNote = NoteEntries.placedIn(note.body).filterNot { LineMarks.of(it.line).isSectionHeading }

        val lines = asked.options.associateWith { option ->
            inNote.singleOrNull { option == it.line || option == it.label }
        }

        val found = lines.mapNotNull { (option, line) -> line?.let { option to it } }.toMap()
        return if (found.size > 1) found else emptyMap()
    }
}
