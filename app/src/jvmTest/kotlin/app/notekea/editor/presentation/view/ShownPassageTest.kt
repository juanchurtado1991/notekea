package app.notekea.editor.presentation.view

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A passage selected to be read, as a source cited in the chat is (the developer's request of 2026-11-14), and any
 * other selection or cursor: the lines stay as the note reads, their Markdown marks hidden, but in Source.
 */
class ShownPassageTest {
    private fun shownText(selection: TextRange, isSource: Boolean = false): String {
        val page = EditorPageState(
            TextFieldState(BODY, selection),
            LazyListState(),
            FocusRequester(),
            { isSource }
        )

        page.hasFocus = true

        return page.shown.text
    }

    @Test
    fun `a selection and a cursor keep the marks hidden, and Source shows them`() {
        val passage = TextRange(2, 10)

        assertEquals(
            listOf(READ, READ, BODY),
            listOf(
                shownText(passage),
                shownText(TextRange(4)),
                shownText(passage, true)
            )
        )
    }

    private companion object {
        const val BODY = "A **bold** word"
        const val READ = "A bold word"
    }
}
