package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.markdown.LineMarks
import app.notekea.feature.chat.domain.turn.TaskPart
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.LinePlace

/** A line that fits without every word of the thing is only nearest, so even a note's only entry is not assumed. */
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

        return targetSaid(if (earlier == null) said else newest.own)
    }

    private fun targetOfChosen(chosen: FrameEntry): FrameTarget =
        FrameTarget(note.path, listOf(chosen), lines = linesBy(said, setOf(chosen)))

    private fun targetGoingOn(before: FrameEntry): FrameTarget {
        val lines = linesBy(if (newest.own.contains(reply.words.trim(), true)) said else newest.own, setOf(before))
        return FrameTarget.openOn(note.path, listOf(before) + sayingMoreThan(before, lines), lines, today)
    }

    private fun sayingMoreThan(before: FrameEntry, lines: CandidateLines): List<FrameEntry> {
        val said = lines.wordsIn(before).mentioned
        return lines.entries.filterNot { said.containsAll(lines.wordsIn(it).mentioned) }
    }

    private fun targetSaid(words: String): FrameTarget {
        val lines = linesBy((listOf(words) + newest.typedReplies).joinToString(" "))
        val fits = lines.fitting()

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
        CandidateLines.of(Wording(thing, newest.own, task.spoken), note, candidates, today, chosen)

    private fun answered(): FrameEntry? = newest.after
        .filterIsInstance<TaskPart.Answered>()
        .filter { it.chosen == null }
        .firstNotNullOfOrNull { linesAsked(it)[it.answer] }

    private fun linesAsked(asked: TaskPart.Answered): Map<String, FrameEntry> {
        val inNote = NoteEntries.placedIn(note.body).filterNot { LineMarks.of(it.line).isSectionHeading }

        val lines = asked.options.associateWith { option ->
            inNote.singleOrNull { option == it.line || option == it.label }
        }

        val found = lines.mapNotNull { (option, line) -> line?.let { option to it } }.toMap()
        return if (found.size > 1) found else emptyMap()
    }
}
