package app.notekea.feature.chat.presentation.model

data class AgentMoveLine(
    val move: String,
    val target: String,
    val isChange: Boolean = false
)
