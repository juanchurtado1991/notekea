package app.notekea.feature.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.chat.domain.AnswerFeedback
import app.notekea.feature.chat.domain.FeedbackExpected
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChatFeedbackTest {
    @Test
    fun `a thumbs down is told, and under one the expectation chosen`() {
        val rated = mutableListOf<Boolean>()
        val expected = mutableListOf<FeedbackExpected>()

        runComposeUiTest {
            setContent {
                NotekeaTheme(false) {
                    ChatFeedback(
                        { rated += it },
                        { expected += it },
                        AnswerFeedback(false)
                    )
                }
            }

            onNodeWithContentDescription("Bad answer").performClick()
            onNodeWithText("Wrong note").performClick()
        }

        assertEquals(listOf<Any>(false, FeedbackExpected.WRONG_NOTE), rated + expected)
    }
}
