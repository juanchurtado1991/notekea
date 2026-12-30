package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class EditorRenameScrollTest {
    private val memory = ScrollMemory()
    private var state by mutableStateOf(EditorState(AREPAS, visit = 1))

    @Test
    fun `a note renamed stays where it was scrolled, and is remembered there by its new name`() = runComposeUiTest {
        val buffer = TextFieldState(BODY, TextRange(0))

        setContent {
            NotekeaTheme(false) {
                EditorContent(state, buffer, PreviewPlatformConventions.linux, {}, scrollMemory = memory)
            }
        }

        waitForIdle()
        onNode(hasScrollToIndexAction()).performScrollToIndex(SCROLLED_TO)
        waitForIdle()
        val before = shownParagraphs()

        runOnIdle { state = state.copy(notePath = PANCAKES) }
        waitForIdle()

        assertEquals(before, shownParagraphs())
        assertEquals(SCROLLED_TO, memory.of(PANCAKES).item)
    }

    private fun ComposeUiTest.shownParagraphs(): List<Int> = (1..PARAGRAPHS).filter { number ->
        onAllNodesWithText("Paragraph $number.").fetchSemanticsNodes().isNotEmpty()
    }

    private companion object {
        const val PARAGRAPHS = 80
        const val SCROLLED_TO = 40
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val PANCAKES = RelativePath("Recipes/Pancakes.md")
        val BODY = (1..PARAGRAPHS).joinToString("\n\n") { "Paragraph $it." }
    }
}
