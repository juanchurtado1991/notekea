package app.notekea.chat.domain.skill

import app.notekea.chat.domain.loop.route.WorkKind

/**
 * Short instructions for one kind of work (`docs/agent-loop.md`): its [name], a [description] the router chooses it
 * by, the [instructions] given only when it is chosen, the [work] whose tools it needs, the [tools] a turn is
 * given only when it is chosen, those it is never given then ([instead]), and what an append of its turn holds.
 */
data class Skill(
    val name: String,
    val description: String,
    val instructions: String,
    val work: WorkKind? = null,
    val tools: Set<String> = emptySet(),
    val instead: Set<String> = emptySet(),
    val appends: Regex? = null,
    // Its work is an answer in the chat unless the request asks for a note: a summary of the meetings, written.
    val isAnswer: Boolean = false
)
