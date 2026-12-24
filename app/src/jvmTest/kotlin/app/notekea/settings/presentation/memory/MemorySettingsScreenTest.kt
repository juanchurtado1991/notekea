package app.notekea.settings.presentation.memory

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.presentation.designsystem.components.NotekeaDialog
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.resources.Res
import app.notekea.resources.settings_memory_left_out
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals

/** Chat memory's typed fields: what was typed and not entered is saved however the page goes away. */
@OptIn(ExperimentalTestApi::class)
class MemorySettingsScreenTest {
    private val committed = mutableListOf<MemorySettingsIntent>()
    private val guard = WindowCloseGuard()
    private var isShown by mutableStateOf(true)

    private fun ComposeUiTest.typeCountry(isInDialog: Boolean) {
        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(LocalWindowCloseGuard provides guard) {
                    when {
                        !isShown -> {}

                        isInDialog -> {
                            NotekeaDialog({}, Modifier.size(780.dp, 580.dp)) { Page() }
                        }

                        else -> {
                            Page()
                        }
                    }
                }
            }
        }

        onNode(matcher = hasSetTextAction() and hasText("Costa Rica")).run {
            performClick()
            performTextReplacement("Colombia")
        }

        assertEquals(emptyList(), committed)
    }

    @Composable
    private fun Page() = MemorySettings(
        MemorySettingsState(true, fields = mapOf(MemoryField.COUNTRY to "Costa Rica")),
        { intent ->
            when (intent) {
                is MemorySettingsIntent.OnFieldCommit -> {
                    committed += intent
                }

                is MemorySettingsIntent.OnFlushRequest -> {
                    intent.done.complete(Unit)
                }

                else -> {}
            }
        },
        null
    )

    @Test
    fun `a field typed and not entered is saved when its page is left`() = runComposeUiTest {
        typeCountry(isInDialog = false)
        isShown = false
        waitForIdle()
        assertEquals(COMMITTED, committed)
    }

    @Test
    fun `a field typed and not entered is saved when Settings closes`() = runComposeUiTest {
        typeCountry(isInDialog = true)
        isShown = false
        waitForIdle()
        assertEquals(COMMITTED, committed)
    }

    @Test
    fun `a field typed and not entered is saved when the window closes`() = runComposeUiTest {
        typeCountry(isInDialog = true)
        runOnUiThread { runBlocking { guard.beforeClose() } }
        assertEquals(COMMITTED, committed)
    }

    @Test
    fun `a line the chat is not given says so in the place of where it came from`() = runComposeUiTest {
        val lines = listOf("I like tea" to "one origin", "I like bread" to "another origin")
            .map { (text, origin) -> MemoryLine(MemorySection.ANSWERS, text, origin) }

        var said = ""

        setContent {
            said = stringResource(Res.string.settings_memory_left_out)

            NotekeaTheme(false) {
                MemorySettings(MemorySettingsState(true, lines = lines, leftOut = setOf(lines.last())), {}, null)
            }
        }

        assertEquals(
            listOf(1, 0, 1),
            listOf("one origin", "another origin", said).map { shown ->
                onAllNodes(hasText(shown), useUnmergedTree = true).fetchSemanticsNodes().size
            }
        )
    }

    private companion object {
        val COMMITTED = listOf<MemorySettingsIntent>(
            MemorySettingsIntent.OnFieldCommit(MemoryField.COUNTRY, "Colombia")
        )
    }
}
