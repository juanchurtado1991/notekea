package app.notekea.feature.chat.domain.answer

import app.notekea.core.common.files.RelativePath

data class AnswerSource(
    val number: Int,
    val note: RelativePath,
    val headingPath: List<String>,
    val range: IntRange,
    val text: String
)
