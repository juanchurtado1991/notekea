package app.notekea.chat.eval

import app.notekea.feature.chat.domain.frame.TaskFrame

/** One task's frame against what the task needs: asked back or not. */
internal class FrameVerdict(
    val task: String,
    val mustAsk: Boolean,
    val calls: List<TracedCall>,
    val frame: TaskFrame?
) {
    enum class Kind(val written: String) {
        HIT("open, and must ask"),
        MISS("not open, and must ask"),
        FALSE_ALARM("open, and must not ask"),
        QUIET("not open, and must not ask")
    }

    val isOpen: Boolean = frame?.isOpen == true

    val kind: Kind = when {
        mustAsk && isOpen -> Kind.HIT
        mustAsk -> Kind.MISS
        isOpen -> Kind.FALSE_ALARM
        else -> Kind.QUIET
    }
}
