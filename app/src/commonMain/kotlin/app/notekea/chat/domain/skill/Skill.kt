package app.notekea.chat.domain.skill

import app.notekea.chat.domain.loop.route.WorkKind

/**
 * Short instructions for one kind of work (`docs/agent-loop.md`): its [name], a [description] the router chooses it
 * by, the [instructions] the loop is given only when it is chosen, and the [work] whose tools it needs, if one.
 */
data class Skill(
    val name: String,
    val description: String,
    val instructions: String,
    val work: WorkKind? = null
)
