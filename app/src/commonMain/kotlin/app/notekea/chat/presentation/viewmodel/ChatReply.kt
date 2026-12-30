package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.replies.HelpTopic
import app.notekea.core.notes.domain.RelativePath

internal sealed interface ChatReply {
    data class Talk(val note: RelativePath?) : ChatReply

    data class Help(val request: String, val topics: List<HelpTopic>?) : ChatReply

    data object Overview : ChatReply
}
