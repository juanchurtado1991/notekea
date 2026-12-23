package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.turn.TurnTask

/** What a turn that ended asking back leaves open: the [options] to choose from, and the [task] the choice goes on. */
data class TurnAsked(val task: TurnTask, val options: List<String>)
