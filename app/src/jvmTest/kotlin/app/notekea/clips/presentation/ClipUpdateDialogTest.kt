package app.notekea.clips.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.clips.domain.UpdateStep
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test

/** What the update of the web sources says when it ends. */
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
