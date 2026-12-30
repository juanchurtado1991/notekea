package app.notekea.chat.domain

data class AnswerFeedback(val isGood: Boolean, val expected: FeedbackExpected? = null)
