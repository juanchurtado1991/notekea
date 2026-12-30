package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PlaceClickTest {
    @Test
    fun `a click waits for the text on screen to be the note's, and is placed in it`() = runComposeUiTest {
        lateinit var measurer: TextMeasurer
        setContent { measurer = rememberTextMeasurer() }

        runOnIdle {
            val buffer = TextFieldState(LONG, TextRange(0))
            val page = EditorPageState(buffer, LazyListState(), FocusRequester(), { false })
            val old: TextLayoutResult = measurer.measure("Short")
            val waiting = EditorPageState.Placement(LONG.length, Offset(Float.MAX_VALUE, 0f), null)

            page.layout = { old }
            val isPlacedInOld = page.place(waiting)
            page.layout = { measurer.measure(LONG) }

            assertEquals(listOf(false, true), listOf(isPlacedInOld, page.place(waiting)))
            assertEquals(TextRange(LONG.length), buffer.selection)
        }
    }

    private companion object {
        const val LONG = "A line much longer than the one the field still draws"
    }
}
