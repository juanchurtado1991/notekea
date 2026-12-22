package app.notekea.core.notes.domain.tasks

import app.notekea.core.domain.markdown.MarkdownSyntax

/** [stateIndex] is the character between the brackets. */
data class TaskMarker(
    val stateIndex: Int,
    val isDone: Boolean
) {
    /** After its box and the space that follows it; clamp it to the line's end. */
    val textStart: Int get() = textStartOf(stateIndex)

    /** `x` checks it, a space unchecks it. */
    val toggledState: Char get() = if (isDone) MarkdownSyntax.TASK_OPEN_STATE else MarkdownSyntax.TASK_DONE_STATE

    companion object {
        // From the state to the task's text: the state, `]` and a space (`x] `).
        private const val BOX_END = 3

        fun textStartOf(stateIndex: Int): Int = stateIndex + BOX_END
    }
}
