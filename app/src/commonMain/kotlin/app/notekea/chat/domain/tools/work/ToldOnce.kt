package app.notekea.chat.domain.tools.work

/** What a turn was told already, so it is not told again: a [Told], and what of when it is told of several. */
class ToldOnce {
    private val told = mutableSetOf<Pair<Told, String>>()

    /** Whether [about] is told now for the first time. */
    fun add(about: Told, of: String = ""): Boolean = told.add(about to of)

    fun has(about: Told, of: String = ""): Boolean = (about to of) in told
}
