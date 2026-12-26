package app.notekea.chat.domain.frame

import app.notekea.core.notes.domain.RelativePath

/**
 * A note a task can mean, and all the entries inside it the task can mean ([entries] empty: the whole note), with those
 * [offered] to choose among them; [isGuessed] when the note is the model's own pick, which neither the task's words nor
 * the memory settled, [isNear] when its one entry writes some of the words said for it and not all, and [isCut] when
 * more fit than are offered.
 */
data class FrameTarget(
    val note: RelativePath,
    val entries: List<FrameEntry> = emptyList(),
    val offered: List<FrameEntry> = entries,
    val isGuessed: Boolean = false,
    val isNear: Boolean = false,
    val isCut: Boolean = false
)
