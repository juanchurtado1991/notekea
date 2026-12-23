package app.notekea.core.presentation.platform

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class WindowCloseGuardTest {
    private val guard = WindowCloseGuard()

    @Test
    fun `closing runs every registered handler, the most recent first, and none once removed`() = runTest {
        val ran = mutableListOf<String>()

        guard.register { ran.add("tree") }

        val removeEditor = guard.register { ran.add("editor") }

        guard.beforeClose()
        removeEditor()
        guard.beforeClose()

        assertEquals(
            listOf("editor", "tree", "tree"),
            ran
        )
    }

    @Test
    fun `a stuck handler is given up after its timeout, so the window still closes`() = runTest {
        val ran = mutableListOf<String>()
        guard.register { ran.add("after") }
        guard.register { awaitCancellation() }
        guard.beforeClose()
        assertEquals(listOf("after"), ran)
    }

    // The vault's handlers shared one time: a stuck one took the others', and the answer of a note not kept.
    @Test
    fun `a part of the window keeps what each of its handlers answered, and their times`() = runTest {
        val ran = mutableListOf<String>()
        val vault = WindowCloseGuard()
        guard.register(vault)
        vault.register { ran.add("tree") }
        vault.register { awaitCancellation() }
        vault.register { false }

        assertEquals(false to listOf("tree"), guard.beforeClose() to ran)
    }

    @Test
    fun `a window that failed is never asked, and a question it was showing no longer holds the close`() = runTest {
        guard.register { false }
        val asking = async { guard.mayClose() }
        runCurrent()

        guard.stopAsking()

        assertEquals(true to true, asking.await() to guard.mayClose())
    }

    @Test
    fun `closing asks only when a handler could not keep its text, and does as answered`() = runTest {
        var isKept = true
        guard.register { isKept }
        val withoutAsking = guard.mayClose()
        isKept = false

        val answered = listOf(false, true).map { answer ->
            val closing = async { guard.mayClose() }
            runCurrent()
            guard.question?.complete(answer)
            closing.await()
        }

        assertEquals(
            Triple(true, listOf(false, true), null),
            Triple(withoutAsking, answered, guard.question)
        )
    }
}
