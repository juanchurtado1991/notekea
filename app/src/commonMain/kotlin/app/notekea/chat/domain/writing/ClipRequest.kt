package app.notekea.chat.domain.writing

import app.notekea.chat.domain.turn.TaskChoice
import app.notekea.chat.domain.turn.TurnTask

/**
 * The task of an answer to the question of a page's links ([SectionAsked]): the choice, and the words that tell it to
 * the model.
 */
object ClipRequest {
    private const val ONLY = "clip only "
    private const val CLIP = "clip "
    private const val LINKED = " with its linked pages"
    private const val EVERY = " with all its linked pages"
    private const val FULL = ", the whole documentation"
    private const val COUNT_FIRST = ", count first"

    fun of(url: String, asked: ClipAsked): TurnTask = TurnTask(saidOf(url, asked), choice = TaskChoice.Clip(asked))

    private fun saidOf(url: String, asked: ClipAsked): String {
        if (asked.isOnly) return "$ONLY$url"

        val depth = when {
            asked.depth >= ClipAsked.FULL_DEPTH -> FULL
            asked.depth > 1 -> ", ${asked.depth} levels deep"
            else -> ""
        }

        val linked = if (asked.isEvery) EVERY else LINKED
        val count = if (asked.isCounted) COUNT_FIRST else ""
        return "$CLIP$url$linked$depth$count"
    }
}
