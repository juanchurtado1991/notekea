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
    // The line it asks about writes no word of the task as it is: it may be in another language than its note.
    val isUnsaid: Boolean = false,
    // The other notes the task names, by a word or a day the one it means does not write: "the work budget" copied into
    // the home one.
    private val named: Set<RelativePath> = emptySet()
) {
    val notes: List<RelativePath> = targets.map { it.note }.distinct()

    /** The condition that picks the notes out, whole: the task's words for them, and what tells them apart. */
    val condition: String = listOfNotNull(words, which)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    private val entries: List<FrameEntry> = targets.flatMap { it.entries }.distinct()

    private val isOne = count == FrameCount.ONE

    // Several meant and none of those shown picked: the notes are still to find.
    private val isSeveralUnpicked = count == FrameCount.SEVERAL && notes.isEmpty()

    /** The notes the person must choose between: the task means one, and its words fit several. */
    val openNotes: List<RelativePath> = notes
        .takeIf {
            isOne && it.size > 1
        }.orEmpty()

    /** The entries of the one note the person must choose between: "the appointment" in a note of three. */
    val openEntries: List<FrameEntry> = entries
        .takeIf {
            isOne &&
                notes.size == 1 &&
                it.size > 1
        }.orEmpty()

    val isOpen: Boolean = openNotes.isNotEmpty() || openEntries.isNotEmpty()

    /** The one note the task means, when its words fit that one alone. */
    val meant: RelativePath? = notes.singleOrNull()?.takeIf { isOne }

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
    private val namedLine: FrameEntry? = targets
        .singleOrNull()
        ?.asked
        ?.named()
        ?.takeIf { it in openEntries }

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

        // One left that the request writes no word of may be no more than the only one there is.
        val asked = ofTicked().targets.first().asked
        return openOn(open.filter { open.size > 1 || asked.isTold(it) }, asked, today)
    }

    /** The frame that looks at a task marked done: a line that is none still to do is not it, nor in doubt with it. */
    fun ofTicked(): TaskFrame = copy(
        targets = targets.map { target -> target.copy(asked = target.asked.only { LineEdit.isOpen(it.line) }) }
    )

    /**
     * The frame that asks, on [today], between [line], one of [meant] a change is to, and those the request does not
     * tell it from, with the lines [beside] it changed too; null when it tells it from every other, or it is the one
     * the person or the words settled.
     */
    fun doubting(line: FrameEntry, beside: List<FrameEntry>, today: String?): TaskFrame? {
        val asked = targets.singleOrNull()?.takeIf { meant != null && line != entry }?.asked ?: return null
        val rivals = asked.rivalsOf(line, beside)
        if (rivals.isEmpty()) return null

        // In the note's order; a line that is no item, a paragraph, comes last.
        val open = openOn((asked.lines.filter { it == line || it in rivals } + line).distinct(), asked, today, line)
        return open.copy(isUnsaid = asked.isUnsaid(line))
    }

    /** What the newest message of [task] says, and its words for its thing: those the frame's one note was read by. */
    internal fun saidOf(task: TurnTask): SaidWords = targets.singleOrNull()?.asked?.said
        ?: SaidWords((listOf(condition) + task.newest.typedReplies).joinToString(" "), task.newest.own)

    /**
     * The same [task], asked on [today], of a line of [note] that is changed, read by the notes [shown], and by what it
     * says [inItsLanguage] too. What the frame settled of the note stays, with the lines it took as chosen; of another
     * note, those the person chose.
     */
    internal fun on(
        note: FrameCandidates.Candidate,
        shown: List<FrameCandidates.Candidate>,
        task: TurnTask,
        today: String?,
        inItsLanguage: SaidWords? = null
    ): TaskFrame {
        // Each on its own line: the first word of a sentence is no name.
        val said = listOfNotNull(saidOf(task), inItsLanguage)
        val thing = said.joinToString("\n") { it.thing }
        val request = said.joinToString("\n") { it.request }
        val target = targets.singleOrNull { it.note == note.path }

        val chosen = target?.asked?.chosen
            ?: task.choices.mapNotNull { it.chosen?.takeIf { one -> one.note == note.path }?.entry }.toSet()

        val asked = AskedLine.of(thing, request, note, shown, today, chosen)
        return copy(targets = listOf((target ?: FrameTarget(note.path)).copy(asked = asked)))
    }

    /** The frame of a request that changes nothing: of the notes left open each is read, for none is at risk. */
    fun ofReading(): TaskFrame = if (openNotes.isEmpty()) this else copy(count = FrameCount.SEVERAL, isRead = true)

    // Open on the [lines] of its one note, as many offered as can be, [one] always among them.
    private fun openOn(lines: List<FrameEntry>, asked: AskedLine, today: String?, one: FrameEntry? = null): TaskFrame {
        val nearest = FrameOffer.of(lines, today) { it.line }
        val offered = if (one == null || one in nearest) nearest else nearest.dropLast(1) + one
        val target = FrameTarget(notes.first(), lines, offered, isCut = offered.size < lines.size, asked = asked)
        return copy(targets = listOf(target.copy(isGuessed = isGuessed)))
    }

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
            "The task means ${meant.bare()}" + entry?.let { ", its entry \"${it.line}\"" }.orEmpty() +
                namedLine?.let { ", and names of its lines \"${it.line}\" alone" }.orEmpty() +
                ". Work on it; never ask which note."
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
