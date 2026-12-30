package app.notekea.feature.chat.domain.tools.work

class ToldOnce {
    private val told = mutableSetOf<Pair<Told, String>>()

    fun add(about: Told, of: String = ""): Boolean = told.add(about to of)

    fun has(about: Told, of: String = ""): Boolean = (about to of) in told
}
