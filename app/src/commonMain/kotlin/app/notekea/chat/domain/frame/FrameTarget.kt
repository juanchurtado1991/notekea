package app.notekea.chat.domain.frame

import app.notekea.core.notes.domain.RelativePath

/**
 * A note a task can mean, and all the entries inside it the task can mean ([entries] empty: the whole note), with those
 * [offered] to choose among them; [isGuessed] when the note is the model's own pick, which neither the task's words nor
 * the memory settled, and [isCut] when more fit than are offered. What the task says of a line of the note is [asked].
 */
data class FrameTarget(
    val note: RelativePath,
    val entries: List<FrameEntry> = emptyList(),
    val offered: List<FrameEntry> = entries,
    val isGuessed: Boolean = false,
    val isCut: Boolean = false,
    val asked: AskedLine = AskedLine(entries)
)
