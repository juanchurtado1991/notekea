package app.notekea.feature.chat.domain.understand

import app.notekea.feature.chat.domain.replies.HelpTopic
import app.notekea.feature.chat.domain.skill.Skill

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

    val isOnlyAsked: Boolean get() = kind == WorkKind.ASK && asked?.changes?.isEmpty() == true
}
