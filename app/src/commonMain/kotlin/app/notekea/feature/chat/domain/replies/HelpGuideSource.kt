package app.notekea.feature.chat.domain.replies

fun interface HelpGuideSource {
    suspend fun load(): HelpGuide
}
