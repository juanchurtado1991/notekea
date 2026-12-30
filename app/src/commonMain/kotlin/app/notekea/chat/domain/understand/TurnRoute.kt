package app.notekea.chat.domain.understand

import app.notekea.chat.domain.replies.HelpTopic
import app.notekea.chat.domain.skill.Skill

data class TurnRoute(
    val kind: WorkKind,
    val skill: Skill?,
    val isWeb: Boolean = false,
    val withheld: Set<String> = emptySet(),
    val asked: Asked? = null,
    val aboutPerson: Boolean? = null,
    val topics: List<HelpTopic>? = null
) {
    val isPrivate: Boolean get() = aboutPerson == true
}
