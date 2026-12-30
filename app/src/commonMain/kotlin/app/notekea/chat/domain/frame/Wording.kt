package app.notekea.chat.domain.frame

internal data class Wording(val thing: String, val request: String) {
    fun with(other: Wording): Wording = Wording("$thing\n${other.thing}", "$request\n${other.request}")
}
