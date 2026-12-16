package app.notekea.chat.domain.loop.route

import app.notekea.chat.domain.skill.Skill

/**
 * What the router chose for a request. [isWeb] as research written into a note asks for the web whatever its kind;
 * [isPrivate] when that is of a private person; [withheld], the tools of the skills not chosen; [writes], null when
 * the router did not ask it.
 */
data class TurnRoute(
    val kind: WorkKind,
    val skill: Skill?,
    val isWeb: Boolean = false,
    val withheld: Set<String> = emptySet(),
    val isPrivate: Boolean = false,
    val writes: Writes? = null
)
