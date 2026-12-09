package app.notekea.chat.domain

/**
 * What the person said of how a turn went: good or not ([isGood]), and, when not, what they [expected] instead. Kept
 * with the turn in the vault's chat history, where each one is a case to look into (the goal of 2026-12-08).
 */
data class AnswerFeedback(
    val isGood: Boolean,
    val expected: FeedbackExpected? = null
)
