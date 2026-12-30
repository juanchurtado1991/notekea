package app.notekea.chat.data

import com.ghost.serialization.annotations.GhostSerialization

/**
 * What was said after a task's first message: a [message] that goes on, with the [pages] ticked under it, or the
 * [answer] to a [question] back, with what it [chosen] of its [options] and what is
 * [offered] by them.
 */
@GhostSerialization
data class StoredTaskPart(
    val message: String? = null,
    val question: String = "",
    val answer: String = "",
    val options: List<String> = emptyList(),
    val chosen: StoredChosen? = null,
    val pages: List<String> = emptyList(),
    val offered: List<StoredChosen> = emptyList()
)
