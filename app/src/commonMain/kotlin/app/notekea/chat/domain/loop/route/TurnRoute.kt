package app.notekea.chat.domain.loop.route

import app.notekea.chat.domain.skill.Skill

/**
 * What the router chose for a request: its kind of work, the skill that fits it, if one does, and whether it asks
 * for the web ([isWeb]), as research written into a note does whatever its kind.
 */
data class TurnRoute(
    val kind: WorkKind,
    val skill: Skill?,
    val isWeb: Boolean = false
)
