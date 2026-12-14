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
    fun `Ctrl Z undoes as the chart opens and after a bar's button is clicked`() =
        runComposeUiTest {
            var undone = 0

            setContent {
                NotekeaTheme(darkTheme = false) {
                    ChartEditor(
                        chart = ChartSamples.ORDERS,
                        actions = ChartEditorActions(
                            onEdit = {},
                            onUndo = {
                                undone++
                            }
                        ),
                        description = DESCRIPTION
                    )
                }
            }

            waitForIdle()
            command(key = Key.Z)
            assertEquals(expected = 1, actual = undone)
            onNodeWithContentDescription(label = "Undo").performClick()
            command(key = Key.Z)
            assertEquals(expected = 3, actual = undone)
        }

    @Test
    fun `Ctrl X cuts the boxes chosen and Ctrl V pastes them`() = runComposeUiTest {
        val chart = ChartSamples.ORDERS
        val edits = mutableListOf<ChartEdit>()

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChartEditor(
                    chart = chart,
                    actions = ChartEditorActions(onEdit = { edits.add(it) }),
                    description = DESCRIPTION
                )
            }
        }

        waitForIdle()
        command(key = Key.A)
        command(key = Key.X)
        command(key = Key.V)
        val ids = chart.nodes.map { it.id }.toSet()

        assertEquals(
            expected = ChartEdit.Remove(ids = ids),
            actual = edits.first()
        )

        val pasted = edits.filterIsInstance<ChartEdit.Paste>().single()

        assertEquals(
            expected = ids,
            actual = pasted.nodes.map { it.id }.toSet()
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
                        shortcut = TODAY,
                        onTrigger = {
                            today++
                        }
                    )

                    NotekeaTheme(darkTheme = false) {
                        // As the window does, every key reaches its shortcuts first.
                        val window =
                            Modifier.onPreviewKeyEvent(onPreviewKeyEvent = dispatcher::dispatch)

                        Box(modifier = window) {
                            ChartEditor(
                                chart = ChartSamples.ORDERS,
                                actions = ChartEditorActions(onEdit = { edits.add(it) }),
                                description = DESCRIPTION
                            )
                        }
                    }
                }
            }

            waitForIdle()
            command(key = Key.A)
            command(key = Key.D)
            assertEquals(expected = 0, actual = today)

            assertEquals(
                expected = 1,
                actual = edits.filterIsInstance<ChartEdit.Paste>().size
            )
        }

    // Ctrl with [key], pressed wherever the window's focus is.
    private fun ComposeUiTest.command(key: Key) {
        // The first root is the window's: a tooltip shown over a button is a root of its own.
        onAllNodes(matcher = isRoot()).onFirst().performKeyInput {
            withKeyDown(key = Key.CtrlLeft) { pressKey(key = key) }
        }

        waitForIdle()
    }

    private companion object {
        const val DESCRIPTION = "Orders"
        val TODAY = Shortcut(key = ShortcutKey.D, modifiers = setOf(ShortcutModifier.CONTROL))
    }
}
