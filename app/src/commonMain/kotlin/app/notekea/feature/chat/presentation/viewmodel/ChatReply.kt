package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.replies.HelpTopic

internal sealed interface ChatReply {
    data class Talk(val note: RelativePath?) : ChatReply

    data class Help(val request: String, val topics: List<HelpTopic>?) : ChatReply

    data object Overview : ChatReply
}
