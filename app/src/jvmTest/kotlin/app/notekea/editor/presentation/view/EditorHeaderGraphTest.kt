package app.notekea.editor.presentation.view

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalGraphOpener
import app.notekea.editor.presentation.model.EditorHeaderData
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals

/** The graph button beside a note's star opens the graph around that note (the developer's ask, 2026-12-14). */
@OptIn(ExperimentalTestApi::class)
class EditorHeaderGraphTest {
    @Test
    fun `the graph button beside the star opens the graph around the note`() = runComposeUiTest {
        val opened = mutableListOf<RelativePath>()

        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(LocalGraphOpener provides { opened += it }) {
                    EditorHeader(
                        EditorState(NOTE),
                        EditorHeaderData(null),
                        PreviewPlatformConventions.linux,
                        {}
                    )
                }
            }
        }

        onNodeWithContentDescription("Open graph").performClick()
        waitForIdle()

        assertEquals(listOf(NOTE), opened)
    }

    private companion object {
        val NOTE = RelativePath("Journal/Riesgos.md")
    }
}
