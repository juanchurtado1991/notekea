package app.notekea.chat.domain.actions

import kotlin.test.Test
import kotlin.test.assertEquals

/** A task's words read plainly, its Markdown left out, to find the task a step names. */
class TaskMatchTest {
    // The sixth review of 2026-12-20: a run of `_` is dropped whole, as InlineMarks.dropped drops it; one `_` was left.
    @Test
    fun `a task's marks are dropped whole, a run of underscores too`() {
        assertEquals(
            expected = listOf("fill the form", "pay rent", "call mom"),
            actual = listOf("Fill the ___ form", "**Pay** ~~rent~~", "`Call` ==mom==").map {
                TaskMatch.plain(text = it)
            }
        )
    }
}
