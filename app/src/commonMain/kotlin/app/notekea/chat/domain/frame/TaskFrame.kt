package app.notekea.chat.domain.frame

import app.notekea.chat.domain.finish.Remembering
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
    val isAsked: Boolean = false
) {
    val notes: List<RelativePath> = targets.map { it.note }.distinct()

    /** The condition that picks the notes out, whole: the task's words for them, and what tells them apart. */
    val condition: String = listOfNotNull(words, which)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    private val entries: List<String> = targets.flatMap { it.entries }.distinct()

    private val isOne = count == FrameCount.ONE

    // Several meant and none of those shown picked: the notes are still to find.
    private val isSeveralUnpicked = count == FrameCount.SEVERAL && notes.isEmpty()

    /** The notes the person must choose between: the task means one, and its words fit several. */
    val openNotes: List<RelativePath> = notes
        .takeIf {
            isOne && it.size > 1
        }.orEmpty()

    /** The entries of the one note the person must choose between: "the appointment" in a note of three. */
    val openEntries: List<String> = entries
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
    val entry: String? = entries.singleOrNull()?.takeIf { meant != null }

    /** The one entry of [note] the task means, null when it means another note or no entry. */
    fun entryOf(note: RelativePath?): String? = entry?.takeIf { meant == note }

    /** Whether the task means more than one thing: those it names, or every one a condition picks out. */
    val isSeveral: Boolean = count == FrameCount.SEVERAL || count == FrameCount.EVERY

    /** What the person chooses between when [isOpen]: the notes by their paths, or the entries as written. */
    val options: List<String> = openNotes
        .map {
            labels[it] ?: it.bare()
        }.ifEmpty { openEntries }

    /** The other notes shown for the task, which it does not mean: a change or an answer from one is held back. */
    val others: List<RelativePath> = candidates.filter {
        it !in notes
    }

    /**
     * The notes that share the name of the one [meant] and are not it: the looking tools do not show them, so an answer
     * mixes none in. None of a guess, as the note meant may be one of them.
     */
    val namesakes: Set<RelativePath> = meant
        ?.takeUnless { isGuessed }
        ?.let { one ->
            others.filterTo(mutableSetOf()) { FrameWords.isNamesake(it, one) }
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

    /** The frame as the loop's prompt tells it; what is left open is asked by the code, once, never by it. */
    fun described(): String = when {
        isOpen && isAsked -> {
            "The person was asked which of these the task means, in this order: ${options.joinToString("; ")}. Their " +
                "answer says which: work on that, and never ask it again."
        }

        meant != null -> {
            "The task means ${meant.bare()}" + entry?.let { ", its entry \"$it\"" }.orEmpty() +
                ". Work on it; never ask which note."
        }

        isSeveralUnpicked -> {
            "The task means several notes. Find each of them; never ask which."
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
