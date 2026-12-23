package app.notekea.chat.domain.understand

import app.notekea.chat.domain.replies.HelpTopic
import app.notekea.chat.domain.skill.Skill

/**
 * What the router chose for a request: [isWeb] asks for the web whatever the kind ([isPrivate] when about a private
 * person), [withheld] are the tools of the skills not chosen, [asked] is null when unreadable, [aboutPerson] null when
 * not asked. [topics] are the guide's a how-to question is about, null when they were not read.
 */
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
