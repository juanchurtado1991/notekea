package app.notekea.chat.domain.plan

/** A chart's file made from what the chat writes of it (steps, and arrows `A -> B: label`); null when it has none. */
fun interface ChartMaker {
    fun fileOf(script: String): String?
}
