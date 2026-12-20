package app.notekea.core.notes.domain.tasks

import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * A Markdown task (`- [ ]` / `- [x]`) found in a note's text: [stateIndex] is where the character between the brackets
 * is, and [isDone] whether it is checked (`x` or `X`).
 */
data class TaskMarker(
    val stateIndex: Int,
    val isDone: Boolean
) {
    /** Where the task's text starts: after its box and the space that follows it (clamp it to the line's end). */
    val textStart: Int get() = textStartOf(stateIndex = stateIndex)

    /** The character that toggles the task: `x` checks it, a space unchecks it. */
    val toggledState: Char get() =
        if (isDone) MarkdownSyntax.TASK_OPEN_STATE else MarkdownSyntax.TASK_DONE_STATE

    companion object {
        // From the state to the task's text: the state, `]` and a space (`x] `).
        private const val BOX_END = 3

        /** Where the text starts of the task whose state is at [stateIndex]. */
        fun textStartOf(stateIndex: Int): Int = stateIndex + BOX_END
    }
}
