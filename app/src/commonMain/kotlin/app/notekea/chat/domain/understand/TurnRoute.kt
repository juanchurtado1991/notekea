package app.notekea.chat.domain.understand

import app.notekea.chat.domain.skill.Skill

/**
 * What the router chose for a request. [isWeb] as research written into a note asks for the web whatever its kind;
 * [isPrivate] when that is of a private person; [withheld], the tools of the skills not chosen; [asked], null when
 * it could not be read; [aboutPerson], whether it is about a private person when the router asked, else null.
 */
data class TurnRoute(
    val kind: WorkKind,
    val skill: Skill?,
    val isWeb: Boolean = false,
    val withheld: Set<String> = emptySet(),
    val isPrivate: Boolean = false,
    val asked: Asked? = null,
    val aboutPerson: Boolean? = null
)
