package app.notekea.feature.chat.domain.prompt

internal object AnswerLinks {
    const val LABEL = "site"

    val ADDRESS = Regex("https?://[^\\s)\\]>\"']+")
}
