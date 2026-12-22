package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.chat.domain.sources.SourceSites

/**
 * What the chat looks further with when the notes lack an answer ([ChatSiteSearch]): the vault's web source sites
 * ([sourceSites], none without the clips feature) and answers from pages just clipped.
 */
class ChatSources(
    val answerFromPages: AnswerFromPagesUseCase,
    val sourceSites: SourceSites?
)
