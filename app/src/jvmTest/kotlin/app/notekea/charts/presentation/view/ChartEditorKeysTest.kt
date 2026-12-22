package app.notekea.charts.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import app.notekea.charts.domain.ChartEdit
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutKey
import app.notekea.core.platform.domain.ShortcutModifier
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalShortcutDispatcher
import app.notekea.core.presentation.platform.ShortcutDispatcher
import app.notekea.core.presentation.platform.WindowShortcut
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chart editor's keys work from the moment it opens, and after one of its bars' buttons is clicked. */
@OptIn(ExperimentalTestApi::class)
class ChartEditorKeysTest {
    @Test
    fun `Ctrl Z undoes as the chart opens and after a bar's button is clicked`() = runComposeUiTest {
        var undone = 0

        setContent {
            NotekeaTheme(false) {
                ChartEditor(
                    ChartSamples.ORDERS,
                    ChartEditorActions(
                        {},
                        {
                            undone++
                        }
                    ),
                    DESCRIPTION
                )
            }
        }

        waitForIdle()
        command(Key.Z)
        assertEquals(1, undone)
        onNodeWithContentDescription("Undo").performClick()
        command(Key.Z)
        assertEquals(3, undone)
    }

    @Test
    fun `Ctrl X cuts the boxes chosen and Ctrl V pastes them`() = runComposeUiTest {
        val chart = ChartSamples.ORDERS
        val edits = mutableListOf<ChartEdit>()

        setContent {
            NotekeaTheme(false) {
                ChartEditor(
                    chart,
                    ChartEditorActions({ edits.add(it) }),
                    DESCRIPTION
                )
            }
        }

        waitForIdle()
        command(Key.A)
        command(Key.X)
        command(Key.V)
        val ids = chart.nodes.map { it.id }.toSet()

        assertEquals(
            ChartEdit.Remove(ids),
            edits.first()
        )

        val pasted = edits.filterIsInstance<ChartEdit.Paste>().single()

        assertEquals(
            ids,
            pasted.nodes.map { it.id }.toSet()
        )
    }

    @Test
    fun `Ctrl D duplicates the boxes chosen, not the window's Today, while the chart has the keys`() =
        runComposeUiTest {
            val dispatcher = ShortcutDispatcher()
            val edits = mutableListOf<ChartEdit>()
            var today = 0

            setContent {
                CompositionLocalProvider(LocalShortcutDispatcher provides dispatcher) {
                    WindowShortcut(
                        TODAY,
                        {
                            today++
                        }
                    )

                    NotekeaTheme(false) {
                        // As the window does, every key reaches its shortcuts first.
                        val window = Modifier.onPreviewKeyEvent(dispatcher::dispatch)

                        Box(window) {
                            ChartEditor(
                                ChartSamples.ORDERS,
                                ChartEditorActions({ edits.add(it) }),
                                DESCRIPTION
                            )
                        }
                    }
                }
            }

            waitForIdle()
            command(Key.A)
            command(Key.D)
            assertEquals(0, today)

            assertEquals(
                1,
                edits.filterIsInstance<ChartEdit.Paste>().size
            )
        }

    // Ctrl with [key], pressed wherever the window's focus is.
    private fun ComposeUiTest.command(key: Key) {
        // The first root is the window's: a tooltip shown over a button is a root of its own.
        onAllNodes(matcher = isRoot()).onFirst().performKeyInput {
            withKeyDown(Key.CtrlLeft) { pressKey(key) }
        }

        waitForIdle()
    }

    private companion object {
        const val DESCRIPTION = "Orders"
        val TODAY = Shortcut(ShortcutKey.D, setOf(ShortcutModifier.CONTROL))
    }
}
