package app.notekea.feature.chat.domain.writing

import app.notekea.feature.chat.domain.actions.ActionProblem

internal class ComposeProblem(val problem: ActionProblem) : RuntimeException()
