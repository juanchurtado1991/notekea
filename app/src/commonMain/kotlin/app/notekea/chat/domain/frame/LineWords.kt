package app.notekea.chat.domain.frame

/**
 * The words of a request one line writes: [all]; of them, those [ofThing], which say what kind of thing it is; and of
 * those, the ones [pointing] to one, its day, names and codes. In "Ana's payment of the 3rd", "payment" is no pointer.
 */
internal class LineWords(
    val all: Set<String>,
    val ofThing: Set<String>,
    val pointing: Set<String>
) {
    /** Whether it writes every pointer [other] does, and more. */
    fun pointsPast(other: LineWords): Boolean =
        pointing.size > other.pointing.size && pointing.containsAll(other.pointing)
}
