package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.finish.Remembering
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.LineEdit

data class TaskFrame(
    val targets: List<FrameTarget>,
    val count: FrameCount,
    val candidates: List<RelativePath>,
    val words: String? = null,
    val which: String? = null,
    val reason: FrameReason = FrameReason.NONE,
    val labels: Map<RelativePath, String> = emptyMap(),
    val isAsked: Boolean = false,
    val isRead: Boolean = false,
    val isOfLine: Boolean = false,
    private val isChoiceGone: Boolean = false,
    private val named: Set<RelativePath> = emptySet()
) {
    val notes: List<RelativePath> = targets.map { it.note }.distinct()

    internal val lines: CandidateLines? = targets.singleOrNull()?.lines

    val isOfOneLine: Boolean = isOfLine && count == FrameCount.ONE

    val condition: String = listOfNotNull(words, which)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    private val entries: List<FrameEntry> = targets.flatMap { it.entries }.distinct()

    private val isOne = count == FrameCount.ONE

    private val isSeveralUnpicked = count == FrameCount.SEVERAL && notes.isEmpty()

    val openNotes: List<RelativePath> = notes
        .takeIf {
            isOne && (it.size > 1 || isChoiceGone)
        }.orEmpty()

    val openEntries: List<FrameEntry> = entries
        .takeIf {
            isOne &&
                notes.size == 1 &&
                it.size > 1
        }.orEmpty()

    val isOpen: Boolean = openNotes.isNotEmpty() || openEntries.isNotEmpty()

    val meant: RelativePath? = notes.singleOrNull()?.takeIf { isOne && openNotes.isEmpty() }

    val isGuessed: Boolean = meant != null && targets.all { it.isGuessed }

    val entry: FrameEntry? = entries.singleOrNull()?.takeIf { meant != null }

    fun entryOf(note: RelativePath?): FrameEntry? = entry?.takeIf { meant == note }

    val isSeveral: Boolean = count == FrameCount.SEVERAL || count == FrameCount.EVERY

    val isEvery: Boolean = count == FrameCount.EVERY

    private val namedLine: FrameEntry? = lines?.named()?.takeIf { it in openEntries }

    private val offered: List<FrameEntry> =
        if (openEntries.isEmpty()) emptyList() else targets.flatMap { it.offered }.distinct()

    val choices: Map<String, Chosen> = openNotes
        .associate { (labels[it] ?: it.bare()) to Chosen(it) }
        .ifEmpty { offered.associate { labelOf(it) to Chosen(notes.first(), it) } }

    val options: List<String> = choices.keys.toList()

    val isCut: Boolean = targets.any { it.isCut }

    fun ofOpenTasks(today: String?): TaskFrame {
        val open = openEntries.filter { LineEdit.isOpen(it.line) }
        if (open.isEmpty()) return this

        val lines = ofUnticked().targets.first().lines
        val isTold = { line: FrameEntry -> !lines.isUnsaid(line) && !lines.mayBeOfAnother(line) }
        return openOn(open.filter { open.size > 1 || isTold(it) }, lines, today)
    }

    fun ofUnticked(): TaskFrame = copy(
        targets = targets.map { target -> target.copy(lines = target.lines.only { LineEdit.isOpen(it.line) }) }
    )

    fun ofEveryLine(): TaskFrame = copy(
        targets = targets.map { it.copy(lines = it.lines.among(NoteEntries.writing(it.lines.everyLine))) }
    )

    fun doubting(line: FrameEntry, beside: List<FrameEntry>): List<FrameEntry> {
        if (meant == null || lines == null || line == entry) return emptyList()

        val rivals = lines.rivalsOf(line, beside)
        if (rivals.isEmpty()) return emptyList()

        return (lines.entries.filter { it == line || it in rivals } + line).distinct()
    }

    internal fun wordingOf(task: TurnTask): Wording = lines?.wording
        ?: Wording((listOf(condition) + task.newest.typedReplies).joinToString(" "), task.newest.own, task.spoken)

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

    fun ofReading(): TaskFrame = if (openNotes.isEmpty()) this else copy(count = FrameCount.SEVERAL, isRead = true)

    private fun openOn(open: List<FrameEntry>, lines: CandidateLines, today: String?): TaskFrame =
        copy(targets = listOf(FrameTarget.openOn(notes.first(), open, lines, today).copy(isGuessed = isGuessed)))

    val others: List<RelativePath> = candidates.filter {
        it !in notes
    }

    val namesakes: Set<RelativePath> = meant
        ?.takeUnless { isGuessed }
        ?.let { one ->
            others.filterTo(mutableSetOf()) { it !in named && FrameWords.isNamesake(it, one) }
        }.orEmpty()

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
