package app.notekea.core.presentation

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class IntentTrailTest {
    private val steps = mutableListOf<String>()

    @AfterTest
    fun stopListening() {
        IntentTrail.listener = null
    }

    @Test
    fun `the trail names what the person did and leaves out what the app feeds itself`() {
        IntentTrail.listener = { steps += it }
        IntentTrail.record(WorkspaceViewModel(), TestIntent.OnTreeChange)
        IntentTrail.record(WorkspaceViewModel(), TestIntent.OnTabSelect)
        assertEquals(listOf("Workspace: OnTabSelect"), steps)
    }

    private class WorkspaceViewModel

    private sealed interface TestIntent {
        data object OnTreeChange :
            TestIntent,
            FeedIntent

        data object OnTabSelect : TestIntent
    }
}
