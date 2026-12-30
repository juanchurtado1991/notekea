package app.notekea.feature.chat.domain

data class AnswerFeedback(val isGood: Boolean, val expected: FeedbackExpected? = null)
