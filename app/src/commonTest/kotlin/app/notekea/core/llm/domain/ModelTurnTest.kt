package app.notekea.core.llm.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ModelTurnTest {
    private val turn = ModelTurn()

    @Test
    fun `one has it at a time, and the one that has it knows that another waits`() = runTest {
        val order = mutableListOf<String>()
        turn.take()
        assertFalse(turn.isWanted)

        val chat = launch {
            turn.take()
            order += "chat"
        }

        runCurrent()
        assertTrue(turn.isWanted)
        assertFalse(turn.tryTake())
        order += "speech"
        turn.giveBack()
        chat.join()

        assertEquals(listOf("speech", "chat"), order)
        assertFalse(turn.isWanted)
    }

    @Test
    fun `an unused model goes after its idle time, and after a pause when another waits`() = runTest {
        turn.take()
        turn.awaitUnused(IDLE_MILLIS)
        assertEquals(IDLE_MILLIS, currentTime)

        val speech = launch { turn.take() }
        turn.awaitUnused(IDLE_MILLIS)
        assertEquals(IDLE_MILLIS + PAUSE_MILLIS, currentTime)

        turn.giveBack()
        speech.join()
    }

    @Test
    fun `one that stops waiting is not waited for`() = runTest {
        turn.take()
        val chat = launch { turn.take() }
        runCurrent()

        chat.cancelAndJoin()

        assertFalse(turn.isWanted)
        turn.giveBack()
        assertTrue(turn.tryTake())
    }

    private companion object {
        const val IDLE_MILLIS = 300_000L
        const val PAUSE_MILLIS = 30_000L
    }
}
