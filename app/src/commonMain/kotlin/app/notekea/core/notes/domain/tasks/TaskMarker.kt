package app.notekea.core.notes.domain.tasks

import app.notekea.core.domain.markdown.MarkdownSyntax

data class TaskMarker(val stateIndex: Int, val isDone: Boolean) {
    val textStart: Int get() = textStartOf(stateIndex)

    val toggledState: Char get() = if (isDone) MarkdownSyntax.TASK_OPEN_STATE else MarkdownSyntax.TASK_DONE_STATE

    companion object {
        private const val BOX_END = 3

        fun textStartOf(stateIndex: Int): Int = stateIndex + BOX_END
    }
}
