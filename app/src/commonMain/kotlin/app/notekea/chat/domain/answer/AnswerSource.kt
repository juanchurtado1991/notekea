package app.notekea.chat.domain.answer

import app.notekea.core.notes.domain.RelativePath

data class AnswerSource(
    val number: Int,
    val note: RelativePath,
    val headingPath: List<String>,
    val range: IntRange,
    val text: String
)
