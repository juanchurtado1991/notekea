package app.notekea.feature.chat.domain.frame

internal data class Wording(val thing: String, val request: String, val language: String? = null) {
    fun with(other: Wording): Wording = copy(thing = "$thing\n${other.thing}", request = "$request\n${other.request}")
}
