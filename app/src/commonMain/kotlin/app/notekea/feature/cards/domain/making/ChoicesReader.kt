package app.notekea.feature.cards.domain.making

fun interface ChoicesReader {
    fun read(json: String): List<String>?
}
