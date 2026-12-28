package app.notekea.chat.domain.frame

import app.notekea.chat.domain.finish.Remembering
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.notes.domain.RelativePath

/**
 * What a task is about: every note, and entry inside one, of those shown ([candidates]) the task's words fit, how many
 * it means ([count]) and what settled it ([reason]). One meant and several fitting is open: the person chooses.
 */
data class TaskFrame(
    val targets: List<FrameTarget>,
    val count: FrameCount,
    val candidates: List<RelativePath>,
    val words: String? = null,
    // What the task says tells its thing from another of its kind ("the one about the sidebar"), or null.
    val which: String? = null,
    val reason: FrameReason = FrameReason.NONE,
    // How each note is offered to choose, by its path: with its title when that tells it apart.
    val labels: Map<RelativePath, String> = emptyMap(),
    // The person was asked to choose between the [options] and answered in words the code settles nothing by.
    val isAsked: Boolean = false,
    // The notes the task's words fit, for a request that changes none: each is read, and nothing is asked.
    val isRead: Boolean = false,
    // The task changes a line already written, in whichever note it is.
    val isOfLine: Boolean = false,
    // The note chosen for an earlier message, which the task goes on with, is no more: the one its words fit now is
    // asked about, though it is one alone.
    private val isChoiceGone: Boolean = false,
    // The other notes the task names, by a word or a day the one it means does not write: "the work budget" copied into
    // the home one.
    private val named: Set<RelativePath> = emptySet()
) {
    val notes: List<RelativePath> = targets.map { it.note }.distinct()

    /** The lines of its one note, by what the task says of them; null when it is of several, or none. */
    internal val lines: CandidateLines? = targets.singleOrNull()?.lines

    /** Whether the task changes one line, in whichever note it is. */
    val isOfOneLine: Boolean = isOfLine && count == FrameCount.ONE

    /** The condition that picks the notes out, whole: the task's words for them, and what tells them apart. */
    val condition: String = listOfNotNull(words, which)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    private val entries: List<FrameEntry> = targets.flatMap { it.entries }.distinct()

    private val isOne = count == FrameCount.ONE

    // Several meant and none of those shown picked: the notes are still to find.
    private val isSeveralUnpicked = count == FrameCount.SEVERAL && notes.isEmpty()

    /** The notes the person must choose between: the task means one, and its words fit several, or one in doubt. */
    val openNotes: List<RelativePath> = notes
        .takeIf {
            isOne && (it.size > 1 || isChoiceGone)
        }.orEmpty()

    /** The entries of the one note the person must choose between: "the appointment" in a note of three. */
    val openEntries: List<FrameEntry> = entries
        .takeIf {
            isOne &&
                notes.size == 1 &&
                it.size > 1
        }.orEmpty()

    val isOpen: Boolean = openNotes.isNotEmpty() || openEntries.isNotEmpty()

    /** The one note the task means, by its words, the person's choice, or the model's pick alone ([isGuessed]). */
    val meant: RelativePath? = notes.singleOrNull()?.takeIf { isOne && openNotes.isEmpty() }

    /** Whether [meant] is the model's own pick, which nothing the person said settled ([FrameTarget.isGuessed]). */
    val isGuessed: Boolean = meant != null && targets.all { it.isGuessed }

    /** The one entry of [meant] the task means, when it is about one entry and fits that one alone. */
    val entry: FrameEntry? = entries.singleOrNull()?.takeIf { meant != null }

    /** The one entry of [note] the task means, null when it means another note or no entry. */
    fun entryOf(note: RelativePath?): FrameEntry? = entry?.takeIf { meant == note }

    /** Whether the task means more than one thing: those it names, or every one a condition picks out. */
    val isSeveral: Boolean = count == FrameCount.SEVERAL || count == FrameCount.EVERY

    /** Whether it means every one there is, so each copy of a line too. */
    val isEvery: Boolean = count == FrameCount.EVERY

    // The one of the lines left open that the request names. Told, never forced: the name may be the new value, as in
    // "give the shift to Marta".
    private val namedLine: FrameEntry? = lines?.named()?.takeIf { it in openEntries }

    private val offered: List<FrameEntry> =
        if (openEntries.isEmpty()) emptyList() else targets.flatMap { it.offered }.distinct()

    /**
     * What the person chooses between when [isOpen], by how each is offered: the notes by their paths, or the entries
     * as written, one written in several parts of the note with the headings it is under.
     */
    val choices: Map<String, Chosen> = openNotes
        .associate { (labels[it] ?: it.bare()) to Chosen(it) }
        .ifEmpty { offered.associate { labelOf(it) to Chosen(notes.first(), it) } }

    val options: List<String> = choices.keys.toList()

    /** Whether more fit than the [options]. */
    val isCut: Boolean = targets.any { it.isCut }

    /**
     * The frame of a task to mark done, asked on [today]: of the lines left open only those still to do, one alone
     * settled; as it is when none of them is.
     */
    fun ofOpenTasks(today: String?): TaskFrame {
        val open = openEntries.filter { LineEdit.isOpen(it.line) }
        if (open.isEmpty()) return this

        // One left that writes no word of the request, or has one only alike, may be no more than the only one.
        val lines = ofUnticked().targets.first().lines
        val isTold = { line: FrameEntry -> !lines.isUnsaid(line) && !lines.mayBeOfAnother(line) }
        return openOn(open.filter { open.size > 1 || isTold(it) }, lines, today)
    }

    /** The frame of the tasks not ticked alone: one marked done is none of the others, nor in doubt with them. */
    fun ofUnticked(): TaskFrame = copy(
        targets = targets.map { target -> target.copy(lines = target.lines.only { LineEdit.isOpen(it.line) }) }
    )

    /**
     * The frame that asks, on [today], between [line], one of [meant] a change is to, and its rivals, with the lines
     * [beside] it changed too; null when it has none.
     */
    fun doubting(line: FrameEntry, beside: List<FrameEntry>, today: String?): TaskFrame? {
        // Of a task of several things, or of none it knows, no one line is the thing.
        if (meant == null || lines == null) return null

        // Settled, by the person or by the words, before it was changed.
        if (line == entry) return null

        val rivals = lines.rivalsOf(line, beside)
        if (rivals.isEmpty()) return null

        // In the note's order; a line that is no item, a paragraph, comes last.
        val open = (lines.entries.filter { it == line || it in rivals } + line).distinct()
        return openOn(open, lines, today, line)
    }

    /** The request of [task] as the frame's one note was read by it, which after a choice is of the newest alone. */
    internal fun wordingOf(task: TurnTask): Wording = lines?.wording
        ?: Wording((listOf(condition) + task.newest.typedReplies).joinToString(" "), task.newest.own)

    /**
     * The same [task], asked on [today], of a line of [note] that is changed, read by the notes [shown], and by what
     * the model [told] of its words for that note. What the frame settled of the note stays, with the
     * lines it took as chosen; of another note, those the person chose.
     */
    internal fun on(
        note: FrameCandidates.Candidate,
        shown: List<FrameCandidates.Candidate>,
        task: TurnTask,
        today: String?,
        told: WordsTold? = null
    ): TaskFrame {
        val own = wordingOf(task)
        val wording = told?.translated?.let { own.with(it) } ?: own
        val target = targets.singleOrNull { it.note == note.path }

        val chosen = target?.lines?.chosen
            ?: task.choices.mapNotNull { it.chosen?.takeIf { one -> one.note == note.path }?.entry }.toSet()

        val lines = CandidateLines.of(wording, note, shown, today, chosen, told?.sameWords ?: SameWords.UNKNOWN)
        return copy(targets = listOf((target ?: FrameTarget(note.path)).copy(lines = lines)))
    }

    /** The frame of a request that changes nothing: of the notes left open each is read, for none is at risk. */
    fun ofReading(): TaskFrame = if (openNotes.isEmpty()) this else copy(count = FrameCount.SEVERAL, isRead = true)

    private fun openOn(
        open: List<FrameEntry>,
        lines: CandidateLines,
        today: String?,
        one: FrameEntry? = null
    ): TaskFrame =
        copy(targets = listOf(FrameTarget.openOn(notes.first(), open, lines, today, one).copy(isGuessed = isGuessed)))

    /** The other notes shown for the task, which it does not mean: a change or an answer from one is held back. */
    val others: List<RelativePath> = candidates.filter {
        it !in notes
    }

    /**
     * The notes that share the name of the one [meant] and are not it: the looking tools do not show them, so an answer
     * mixes none in. None of a guess, as the note meant may be one of them, nor one the task names too.
     */
    val namesakes: Set<RelativePath> = meant
        ?.takeUnless { isGuessed }
        ?.let { one ->
            others.filterTo(mutableSetOf()) { it !in named && FrameWords.isNamesake(it, one) }
        }.orEmpty()

    /**
     * What the question about [openNotes] can be remembered as, once the person picks one: the task's own [words] that
     * meant them, when the task writes them. Never for entries, which are no names.
     */
    fun rememberingOf(task: String): Remembering? {
        val said = words?.trim()?.takeIf {
            it.isNotEmpty() && task.contains(it, true)
        }

        return said
            ?.takeIf { openNotes.isNotEmpty() }
            ?.let { Remembering(it, openNotes) }
    }

    private fun labelOf(entry: FrameEntry): String =
        if (openEntries.count { it.line == entry.line } == 1) entry.line else entry.label

    /** The frame as the loop's prompt tells it; what is left open is asked by the code, once, never by it. */
    fun described(): String = when {
        isOpen && isAsked -> {
            "The person was asked which of these the task means, in this order: ${options.joinToString("; ")}. Their " +
                "answer says which: work on that, and never ask it again."
        }

        meant != null -> {
            val told = meant.bare() + entry?.let { ", its entry \"${it.line}\"" }.orEmpty() +
                namedLine?.let { ", and names of its lines \"${it.line}\" alone" }.orEmpty()

            // Told as the one meant, a guess was worked on over another that fits what was said as well.
            if (isGuessed) {
                "The task seems to mean $told, though nothing the person said settles it. Read it, and work on " +
                    "another note if that one fits what they say better."
            } else {
                "The task means $told. Work on it; never ask which note."
            }
        }

        isSeveralUnpicked -> {
            "The task means several notes. Find each of them; never ask which."
        }

        isRead -> {
            "The task's words fit each of: ${notes.joinToString { it.bare() }}. Read them all, answer from those " +
                "that say it, and say which note each thing is from; never ask which."
        }

        count == FrameCount.SEVERAL -> {
            "The task means each of: ${notes.joinToString { it.bare() }}. Work on all of them; never ask which."
        }

        count == FrameCount.EVERY -> {
            "The task means every note its condition picks out" +
                notes
                    .takeIf { it.isNotEmpty() }
                    ?.let { n -> ", among them ${n.joinToString { it.bare() }}" }
                    .orEmpty() + ". Find them all; never ask which."
        }

        else -> {
            ""
        }
    }
}
