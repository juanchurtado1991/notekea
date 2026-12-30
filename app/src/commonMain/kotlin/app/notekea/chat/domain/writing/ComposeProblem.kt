package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionProblem

internal class ComposeProblem(val problem: ActionProblem) : RuntimeException()
