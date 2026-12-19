package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionProblem

/** Why a step's text could not be written, thrown while it is composed and said in the chat as its [problem]. */
internal class ComposeProblem(val problem: ActionProblem) : RuntimeException()
