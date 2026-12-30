package app.notekea.feature.chat.domain.skill

import app.notekea.feature.chat.domain.understand.WorkKind

data class Skill(
    val name: String,
    val description: String,
    val instructions: String,
    val work: WorkKind? = null,
    val tools: Set<String> = emptySet(),
    val instead: Set<String> = emptySet(),
    val appends: Regex? = null,
    val isAnswer: Boolean = false
)
