package app.notekea.feature.chat.presentation.model

import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.resources.Res
import app.notekea.resources.chat_web_blocked
import app.notekea.resources.chat_web_nothing
import app.notekea.resources.chat_web_offline
import org.jetbrains.compose.resources.StringResource

internal val WebSearchProblem.line: StringResource
    get() = when (this) {
        WebSearchProblem.OFFLINE -> Res.string.chat_web_offline
        WebSearchProblem.BLOCKED -> Res.string.chat_web_blocked
        WebSearchProblem.NOTHING_FOUND -> Res.string.chat_web_nothing
    }
