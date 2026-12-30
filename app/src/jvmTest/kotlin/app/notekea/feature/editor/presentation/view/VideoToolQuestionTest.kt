package app.notekea.feature.editor.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.VideoToolRequest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class VideoToolQuestionTest {
    @Test
    fun `the question says what is downloaded, its size and from whom, and each button answers it`() =
        runComposeUiTest {
            val answers = mutableListOf<EditorIntent>()

            setContent {
                NotekeaTheme(false) { VideoToolQuestion(VideoToolRequest(26_915_834L, 1), { answers += it }) }
            }

            listOf(
                "This video is",
                "FFmpeg",
                "27 MB",
                "Maven Central"
            ).forEach { onNodeWithText(it, true).assertExists() }
            onNodeWithText("Not now").performClick()
            onNodeWithText("Download").performClick()

            assertEquals(
                listOf<EditorIntent>(EditorIntent.OnVideoToolAnswer(false), EditorIntent.OnVideoToolAnswer(true)),
                answers
            )
        }

    @Test
    fun `several videos dropped together are told by their number`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) { VideoToolQuestion(VideoToolRequest(26_915_834L, 3), {}) }
        }

        onNodeWithText("3 videos are over 100 MB", true).assertExists()
    }
}
