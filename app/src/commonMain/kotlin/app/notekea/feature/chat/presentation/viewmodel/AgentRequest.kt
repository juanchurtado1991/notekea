package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.conversation.TurnNote
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.presentation.model.ChatEntry

internal class AgentRequest(
    val entry: ChatEntry,
    val task: TurnTask,
    val history: List<ChatExchange>,
    val lastNotes: List<TurnNote>,
    val lastProperties: List<String>,
    val searched: List<String>,
    val done: List<ActionStep>,
    val waiting: List<ActionStep>,
    val openNote: RelativePath?,
    val scope: Set<RelativePath>?
)
