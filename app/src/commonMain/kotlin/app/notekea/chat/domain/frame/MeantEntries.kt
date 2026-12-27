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
 * 3. The one that alone writes every word of the thing; else the options answered in words, those that fit, or all.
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

    private fun targetOfChosen(chosen: FrameEntry): FrameTarget {
        val clicked = newest.choices.mapNotNull { it.chosen?.takeIf { one -> one.note == note.path }?.entry }
        return FrameTarget(note.path, listOf(chosen), asked = askedBy(said, clicked.toSet() + chosen))
    }

    private fun targetGoingOn(before: FrameEntry): FrameTarget {
        val asked = askedBy(if (newest.own.contains(reply.words.trim(), true)) said else newest.own, setOf(before))
        return openOn(listOf(before) + asked.missedBy(listOf(before)), asked)
    }

    private fun targetSaid(words: String): FrameTarget {
        val asked = askedBy((listOf(words) + newest.typedReplies).joinToString(" "))
        val fits = asked.fitting()

        // What was typed in place of one of the lines asked about is of them, in their order: "the second one".
        val offered = newest.typedReply?.let { linesAsked(it).values.toList() }.orEmpty()

        val open = when {
            fits.size == 1 && asked.isWhole(fits.single()) -> fits
            offered.isNotEmpty() -> offered
            fits.size > 1 -> fits
            else -> note.entries.takeIf { it.size > 1 }.orEmpty()
        }

        return openOn(open, asked)
    }

    private fun askedBy(thing: String, chosen: Set<FrameEntry> = emptySet()): AskedLine =
        AskedLine.of(thing, newest.own, note, candidates, today, chosen)

    private fun openOn(entries: List<FrameEntry>, asked: AskedLine): FrameTarget {
        val offered = FrameOffer.of(entries, today) { it.line }
        return FrameTarget(note.path, entries, offered, isCut = offered.size < entries.size, asked = asked)
    }

    // The entry the person answered with as it was offered, when the model asked and not the code.
    private fun answered(): FrameEntry? = newest.after
        .filterIsInstance<TaskPart.Answered>()
        .filter { it.chosen == null }
        .firstNotNullOfOrNull { linesAsked(it)[it.answer] }

    // The lines the model's question offered, by its options that write one as the note does; none unless two are:
    // "To what?" offers no line, though the note writes one of its options.
    private fun linesAsked(asked: TaskPart.Answered): Map<String, FrameEntry> {
        val written = NoteEntries.placedIn(note.body).filterNot { LineMarks.of(it.line).isSectionHeading }

        val lines = asked.options.associateWith { option ->
            written.singleOrNull { option == it.line || option == it.label }
        }

        val found = lines.mapNotNull { (option, line) -> line?.let { option to it } }.toMap()
        return if (found.size > 1) found else emptyMap()
    }
}
