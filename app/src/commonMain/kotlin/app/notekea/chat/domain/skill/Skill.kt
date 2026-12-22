package app.notekea.chat.domain.skill

import app.notekea.chat.domain.understand.WorkKind

/**
 * Instructions for one kind of work: the router chooses it by [description]; [instructions] and [tools] are given only
 * when it is chosen, [instead] never then.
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
