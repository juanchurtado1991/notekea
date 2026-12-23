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

        guard.register(true) { ran.add("tree") }

        val removeEditor = guard.register(true) { ran.add("editor") }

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
        guard.register(true) { ran.add("after") }
        guard.register(true) { awaitCancellation() }
        guard.beforeClose()
        assertEquals(listOf("after"), ran)
    }

    // A save waiting for a sync's merge was given up as kept, and its text went without a word.
    @Test
    fun `one that keeps text and takes too long has not kept it, and one that only waits for work holds nothing`() =
        runTest {
            val removeWork = guard.register(true) { awaitCancellation() }
            val onlyWork = guard.beforeClose()
            removeWork()
            guard.register(false) { awaitCancellation() }

            assertEquals(true to false, onlyWork to guard.beforeClose())
        }

    // The vault's handlers shared one time: a stuck one took the others', and the answer of a note not kept.
    @Test
    fun `a part of the window keeps what each of its handlers answered, and their times`() = runTest {
        val ran = mutableListOf<String>()
        val vault = WindowCloseGuard()
        guard.register(vault)
        vault.register(true) { ran.add("tree") }
        vault.register(true) { awaitCancellation() }
        vault.register(true) { false }

        assertEquals(false to listOf("tree"), guard.beforeClose() to ran)
    }

    @Test
    fun `a window that failed is never asked, and a question it was showing no longer holds the close`() = runTest {
        guard.register(true) { false }
        val asking = async { guard.mayClose() }
        runCurrent()

        guard.stopAsking()

        assertEquals(true to true, asking.await() to guard.mayClose())
    }

    @Test
    fun `closing asks only when a handler could not keep its text, and does as answered`() = runTest {
        var isKept = true
        guard.register(true) { isKept }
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
