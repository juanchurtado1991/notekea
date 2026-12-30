package app.notekea.feature.chat.domain.turn

object RouteReply {
    const val NO_PERSON = """{"person":"no"}"""

    const val PERSON_ASKED = "You say whether a request asks to find out about a private person"

    fun of(work: String, skill: String = "none"): String = """{"work":"$work","skill":"$skill"}"""
}
