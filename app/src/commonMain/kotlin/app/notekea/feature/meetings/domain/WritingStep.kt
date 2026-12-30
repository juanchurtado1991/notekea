package app.notekea.feature.meetings.domain

import app.notekea.core.common.files.RelativePath

sealed interface WritingStep {
    /** [done] of the [total] there may be to hear ([WritingProgress]); paused while the chat has the memory. */
    data class Writing(val done: Int, val total: Int, val isPaused: Boolean = false) : WritingStep {
        val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total
    }

    data class Done(val note: RelativePath) : WritingStep

    data class Failed(val error: MeetingError) : WritingStep
}
