package app.notekea.feature.chat.domain.frame

internal class LineWords(
    val all: Set<String>,
    val ofThing: Set<String>,
    val pointing: Set<String>,
    val alike: Set<Pair<String, String>>
) {
    val mentioned: Set<String> = ofThing + alike.map { (said, _) -> said }

    fun pointsPast(other: LineWords): Boolean =
        pointing.size > other.pointing.size && pointing.containsAll(other.pointing)
}
