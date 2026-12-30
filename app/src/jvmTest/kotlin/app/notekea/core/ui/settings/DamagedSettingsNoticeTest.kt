package app.notekea.core.ui.settings

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.platform.domain.SettingsDamage
import app.notekea.core.platform.domain.SettingsHealth
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class DamagedSettingsNoticeTest {
    @Test
    fun `settings put back from their copy are said so until the person closes it`() =
        says(SettingsDamage.RESTORED, "put back its last copy")

    @Test
    fun `settings lost are said so until the person closes it`() = says(SettingsDamage.LOST, "starts with new settings")

    @Test
    fun `settings that were missing are not told as damaged`() = says(SettingsDamage.MISSING_RESTORED, "was missing")

    @Test
    fun `whole settings say nothing`() = runComposeUiTest {
        setContent { Notice(null) }

        onAllNodes(hasText("damaged", substring = true)).assertCountEquals(0)
    }

    private fun says(damage: SettingsDamage, words: String) = runComposeUiTest {
        setContent { Notice(damage) }

        onNodeWithText(words, substring = true).assertExists()
        onNodeWithText("Dismiss").performClick()
        waitForIdle()
        onAllNodes(hasText(words, substring = true)).assertCountEquals(0)
    }

    @androidx.compose.runtime.Composable
    private fun Notice(found: SettingsDamage?) = NotekeaTheme(false) {
        DamagedSettingsNotice(
            object : SettingsHealth {
                override val damage = found
            }
        )
    }
}
