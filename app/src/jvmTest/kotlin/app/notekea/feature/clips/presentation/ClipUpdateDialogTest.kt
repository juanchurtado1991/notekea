package app.notekea.feature.clips.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.clips.domain.update.UpdateStep
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ClipUpdateDialogTest {
    @Test
    fun `the notes left alone because the person wrote in them are named`() = runComposeUiTest {
        val done = UpdateStep.Done(edited = listOf(RelativePath("web sources/Sleep.md")))

        setContent {
            NotekeaTheme(false) { ClipUpdateDialog(ClipUpdateState(done, true), {}) }
        }

        onNodeWithText("page changed: Sleep.", true).assertExists()
    }

    @Test
    fun `the notes whose earlier text went to the trash are named`() = runComposeUiTest {
        val rice = RelativePath("web sources/Rice.md")

        setContent {
            NotekeaTheme(false) {
                ClipUpdateDialog(ClipUpdateState(UpdateStep.Done(listOf(rice), copied = listOf(rice)), true), {})
            }
        }

        onNodeWithText(".trash folder: Rice.", true).assertExists()
    }
}
