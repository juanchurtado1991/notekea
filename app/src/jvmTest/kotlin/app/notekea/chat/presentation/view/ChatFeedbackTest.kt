package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.AnswerFeedback
import app.notekea.chat.domain.FeedbackExpected
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The thumbs under a turn: a thumb is clicked, and under a thumbs down what was expected is chosen. */
@OptIn(ExperimentalTestApi::class)
class ChatFeedbackTest {
    @Test
    fun `a thumbs down is told, and under one the expectation chosen`() {
        val rated = mutableListOf<Boolean>()
        val expected = mutableListOf<FeedbackExpected>()

        runComposeUiTest {
            setContent {
                NotekeaTheme(darkTheme = false) {
                    ChatFeedback(
                        onRate = { rated += it },
                        onExpected = { expected += it },
                        feedback = AnswerFeedback(isGood = false)
                    )
                }
            }

            onNodeWithContentDescription(label = "Bad answer").performClick()
            onNodeWithText(text = "Wrong note").performClick()
        }

        assertEquals(
            expected = listOf<Any>(false, FeedbackExpected.WRONG_NOTE),
            actual = rated + expected
        )
    }
}
