package app.notekea.chat.domain.turn

/** The router's reply as a model writes it (`TurnRouter`). */
object RouteReply {
    /** That a request is about no private person. */
    const val NO_PERSON = """{"person":"no"}"""

    /** How the question of whom a request is about starts. */
    const val PERSON_ASKED = "You say whether a request asks to find out about a private person"

    /** A request of the kind [work], done with [skill]. */
    fun of(work: String, skill: String = "none"): String = """{"work":"$work","skill":"$skill"}"""
}
