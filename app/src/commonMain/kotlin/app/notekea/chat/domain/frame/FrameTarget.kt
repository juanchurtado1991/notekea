package app.notekea.chat.domain.frame

import app.notekea.core.notes.domain.RelativePath

/**
 * A note a task can mean, and all the entries inside it the task can mean ([entries] empty: the whole note), with those
 * [offered] to choose among them; [isGuessed] when the note is the model's own pick, which neither the task's words nor
 * the memory settled, and [isCut] when more fit than are offered. The note's [lines] are read by what the task says.
 */
data class FrameTarget(
    val note: RelativePath,
    val entries: List<FrameEntry> = emptyList(),
    val offered: List<FrameEntry> = entries,
    val isGuessed: Boolean = false,
    val isCut: Boolean = false,
    val lines: CandidateLines = CandidateLines(entries)
) {
    internal companion object {
        /** [note] open on its entries [open], as many offered as can be, [one] always among them. */
        fun openOn(
            note: RelativePath,
            open: List<FrameEntry>,
            lines: CandidateLines,
            today: String?,
            one: FrameEntry? = null
        ): FrameTarget {
            val nearest = FrameOffer.of(open, today) { it.line }
            val offered = if (one == null || one in nearest) nearest else nearest.dropLast(1) + one
            return FrameTarget(note, open, offered, isCut = offered.size < open.size, lines = lines)
        }
    }
}
