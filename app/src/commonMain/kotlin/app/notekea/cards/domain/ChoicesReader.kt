package app.notekea.cards.domain

fun interface ChoicesReader {
    fun read(json: String): List<String>?
}
