package app.notekea.core.presentation.platform

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.awt.desktop.QuitResponse
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals

/** Whatever ends Notekea, what is being typed is saved first, once. */
class WindowQuitTest {
    private val closeGuard = WindowCloseGuard()
    private val steps = CopyOnWriteArrayList<String>()
    private val quit = WindowQuit(
        closeGuard,
        CoroutineScope(Dispatchers.Default)
    )

    private fun saving() {
        closeGuard.register(false) {
            delay(SAVE_MILLIS)
            steps += SAVED
            true
        }
    }

    @Test
    fun `the system's quit goes ahead only once the guard is done`() = runBlocking {
        saving()
        val answered = CompletableDeferred<Unit>()

        val response = object : QuitResponse {
            override fun performQuit() {
                steps += QUIT
                answered.complete(Unit)
            }

            override fun cancelQuit() {
                steps += CANCELLED
            }
        }

        SystemQuit(quit = quit).onQuit(response)

        withTimeout(WAIT_MILLIS) { answered.await() }

        assertEquals(
            listOf(SAVED, QUIT),
            steps.toList()
        )
    }

    @Test
    fun `a second way of quitting waits for the same run of the guard`() = runBlocking {
        saving()
        val first = CompletableDeferred<Unit>()
        val second = CompletableDeferred<Unit>()

        quit.request({
            steps += CLOSED
            first.complete(Unit)
        })

        quit.request({
            steps += QUIT
            second.complete(Unit)
        })

        withTimeout(WAIT_MILLIS) { awaitAll(first, second) }

        assertEquals(
            SAVED to setOf(CLOSED, QUIT),
            steps.first() to steps.drop(1).toSet()
        )
    }

    @Test
    fun `text no disk took asks at every quit, and keeping the window open cancels the system's`() = runBlocking {
        closeGuard.register(false) { false }
        val ended = CompletableDeferred<Unit>()

        val response = object : QuitResponse {
            override fun performQuit() {
                steps += QUIT
            }

            override fun cancelQuit() {
                steps += CANCELLED
                ended.complete(Unit)
            }
        }

        SystemQuit(quit).onQuit(response)
        answer(false)
        withTimeout(WAIT_MILLIS) { ended.await() }

        val closed = CompletableDeferred<Unit>()

        quit.request({
            steps += CLOSED
            closed.complete(Unit)
        })

        answer(true)
        withTimeout(WAIT_MILLIS) { closed.await() }

        assertEquals(
            listOf(CANCELLED, CLOSED),
            steps.toList()
        )
    }

    private suspend fun answer(isClosing: Boolean) = withTimeout(WAIT_MILLIS) {
        while (closeGuard.question?.complete(isClosing) != true) delay(1)
    }

    @Test
    fun `a shutdown waits for the guard, and is at once after any other quit`() {
        saving()

        quit.finishBeforeShutdown()
        val saved = steps.toList()
        quit.finishBeforeShutdown()

        assertEquals(
            listOf(listOf(SAVED), listOf(SAVED)),
            listOf(saved, steps.toList())
        )
    }

    private companion object {
        const val CANCELLED = "cancelled"
        const val CLOSED = "closed"
        const val QUIT = "quit"
        const val SAVED = "saved"
        const val SAVE_MILLIS = 50L
        const val WAIT_MILLIS = 5_000L
    }
}
