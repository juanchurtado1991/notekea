package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.conversation.TurnNote
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.core.notes.domain.RelativePath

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
