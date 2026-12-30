package com.testbuddy

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals

class GesturesTest {
    @Test
    fun `what the app writes while a gesture measures waits for the measure to end`() {
        val app = GrowingList()

        val suite = testBuddy("Sample", "1.0") {
            launch { app.Content() }

            automated("T-1", "A list grows under a gesture") {
                ui.onNodeWithText("Row 0").sendMouse {
                    press()
                    release()
                }

                expectText("Row 5")
            }
        }

        val result = SuiteRunner(suite, Files.createTempDirectory("gestures-test")).run().single()

        assertEquals(null, (result as? CaseResult.Failed)?.message)
    }

    /** Compose asks a lazy list for its items, then for its padding, then for its items again. */
    private class GrowingList : PaddingValues {
        private val rows = mutableIntStateOf(1)
        private val events = mutableIntStateOf(0)
        private var hasGrown = false

        @Composable
        fun Content() {
            LazyColumn(
                Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                            onUiThread(::changeLayout)
                        }
                    }
                },
                contentPadding = this
            ) {
                items(rows.intValue) { Text("Row $it") }
            }
        }

        /** The gesture's next event then lays the list out before it is handled. */
        private fun changeLayout() {
            events.intValue++
            Snapshot.sendApplyNotifications()
        }

        override fun calculateTopPadding(): Dp {
            if (events.intValue > 0 && !hasGrown) {
                hasGrown = true
                growOnUiThread()
            }

            return 0.dp
        }

        private fun growOnUiThread() {
            val grown = CountDownLatch(1)

            SwingUtilities.invokeLater {
                rows.intValue = 6
                grown.countDown()
            }

            grown.await(300, TimeUnit.MILLISECONDS)
        }

        override fun calculateBottomPadding(): Dp = 0.dp

        override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp

        override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    }
}
