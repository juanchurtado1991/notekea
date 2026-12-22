package app.notekea.chat.domain.turn

/** The router's reply as a model writes it (`TurnRouter`). */
object RouteReply {
    /** A request of the kind [work], done with [skill]. */
    fun of(work: String, skill: String = "none"): String = """{"work":"$work","skill":"$skill"}"""
}
