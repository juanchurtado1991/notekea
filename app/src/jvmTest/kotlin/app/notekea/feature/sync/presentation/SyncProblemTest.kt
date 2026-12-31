package app.notekea.feature.sync.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.sync.domain.SyncStatus
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SyncProblemTest {
    private fun ComposeUiTest.countOf(text: String) = onAllNodesWithText(text, true).fetchSemanticsNodes().size

    @Test
    fun `what Git said is kept for whoever opens the details, never the message`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                Column { SyncProblem(SyncError.Failed(GIT_WORDS)) }
            }
        }

        val first = listOf(GIT_WORDS, "Your notes are still on this computer").map { countOf(it) }
        onNodeWithText("Technical details").performClick()
        waitForIdle()

        assertEquals(listOf(0, 1) to 1, first to countOf(GIT_WORDS))
    }

    @Test
    fun `a problem with a sentence of its own has no details`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                Column { SyncProblem(SyncError.NotFound) }
            }
        }

        assertEquals(listOf(1, 0), listOf("no repository at this address", "Technical details").map { countOf(it) })
    }

    @Test
    fun `a sync that failed by itself is explained in Settings too`() {
        val problems = listOf(
            SyncStatus.Failed(SyncError.Busy),
            SyncStatus.AuthFailed,
            SyncStatus.Offline,
            SyncStatus.NotConfigured
        ).map { SyncSettingsState(status = it).problem }

        assertEquals(listOf(SyncError.Busy, SyncError.AuthFailed, null, null), problems)
    }

    @Test
    fun `not knowing whether all is synced is explained, and is not said to be a sync that failed`() =
        runComposeUiTest {
            val state = SyncSettingsState(status = SyncStatus.Unknown(SyncError.Failed(GIT_WORDS)))

            setContent {
                NotekeaTheme(false) {
                    Column {
                        SyncStatusItem(state.status, {})
                        state.problem?.let { SyncProblem(it, state.isUnknown) }
                    }
                }
            }

            val texts = listOf("Could not check what is pending", "could not check whether", "Sync could not finish")
            assertEquals(listOf(1, 1, 0), texts.map { countOf(it) })
        }

    private companion object {
        const val GIT_WORDS = "Missing unknown 4b825dc642cb6eb9a060e54bf8d69288fbee4904"
    }
}
