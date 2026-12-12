package app.notekea.chat.domain.loop.frame

import app.notekea.core.notes.domain.RelativePath

/**
 * A note a task can mean, and the entries inside it the task can mean ([entries] empty: the whole note);
 * [isGuessed] when the note is the model's own pick, which neither the task's words, the memory nor its marks settled.
 */
data class FrameTarget(
    val note: RelativePath,
    val entries: List<String> = emptyList(),
    val isGuessed: Boolean = false
)
