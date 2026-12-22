package app.notekea.settings.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Settings over the window: it closes with its ✕ and shows the section asked for. */
@OptIn(ExperimentalTestApi::class)
class SettingsDialogScreenTest {
    private var dismissed = 0
    private var asked by mutableStateOf(SettingsSection.GENERAL)
    private var requests by mutableIntStateOf(0)

    private fun ComposeUiTest.showSettings() {
        val viewModels = testSettingsViewModels()

        setContent {
            NotekeaTheme(false) {
                SettingsDialog(
                    { dismissed++ },
                    PreviewPlatformConventions.linux,
                    { _, _ -> },
                    { _, _ -> },
                    null,
                    asked,
                    viewModels,
                    requests
                )
            }
        }
    }

    @Test
    fun `Settings closes with its close button`() = runComposeUiTest {
        showSettings()
        onNodeWithContentDescription("Close").performClick()
        assertEquals(1, dismissed)
    }

    // On macOS the menu bar asks for About and the shortcuts with Settings already open.
    @Test
    fun `About and the shortcuts asked for show their sections, Settings open or not`() = runComposeUiTest {
        showSettings()

        asked = SettingsSection.ABOUT
        onNodeWithText("Copy diagnostics").assertExists()

        asked = SettingsSection.SHORTCUTS
        onNodeWithText("New note").assertExists()
    }

    @Test
    fun `About asked for again comes back from another section`() = runComposeUiTest {
        asked = SettingsSection.ABOUT
        showSettings()
        onNodeWithText("Appearance").performClick()
        onNodeWithText("Copy diagnostics").assertDoesNotExist()

        requests++
        onNodeWithText("Copy diagnostics").assertExists()
    }
}
