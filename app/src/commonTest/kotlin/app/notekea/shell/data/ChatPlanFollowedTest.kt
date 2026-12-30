package app.notekea.shell.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ChatPlanFollowedTest {
    private val fixture = ChatRunnerFixture()

    @Test
    fun `a new note that a later step moves is opened where it went`() = runTest {
        fixture.holding(emptyMap())

        val done = fixture.run(
            emptyList(),
            ActionStep(ActionKind.CREATE_NOTE, title = "Plan", text = "Beans."),
            ActionStep(ActionKind.MOVE, listOf(RelativePath("Plan.md")), target = RelativePath("Garden"))
        ) as Outcome.Success

        assertEquals(
            listOf<Any?>(RelativePath("Garden/Plan.md"), listOf(RelativePath("Garden/Plan.md"))),
            listOf(done.value.opened, done.value.created)
        )
    }

    @Test
    fun `a new note at the path another one left is opened there`() = runTest {
        val plan = RelativePath("Plan.md")
        fixture.holding(mapOf(plan to "Old."))

        val done = fixture.run(
            emptyList(),
            ActionStep(ActionKind.MOVE, listOf(plan), target = RelativePath("Garden")),
            ActionStep(ActionKind.CREATE_NOTE, title = "Plan", text = "Beans.")
        ) as Outcome.Success

        assertEquals(plan, done.value.opened)
    }
}
