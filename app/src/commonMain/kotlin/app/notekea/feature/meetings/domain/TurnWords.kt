package app.notekea.feature.meetings.domain

/** What the model wrote of [turn]: no [text] is nobody speaking, unless it [isDoubtful], as somebody may have. */
data class TurnWords(val turn: SpeechTurn, val text: String, val isDoubtful: Boolean = false)
