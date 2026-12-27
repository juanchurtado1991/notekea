package app.notekea.chat.domain.frame

/**
 * The words of a request one line writes, [all] of them; those [ofThing], be they plain words, names, codes or its day;
 * and of these the ones [pointing] to one line, which the plain words do not. In "Ana's payment of the 3rd", "payment"
 * is no pointer.
 *
 * [alike] pairs a word of the thing the line does not write with one it writes that begins the same: one starts the
 * other, is of four letters or more and at most two shorter, with no figure in either ([FrameWords.isAlike]). "luis"
 * with its "luisa", "tomatoes" with its "tomato", but never "mario" with "maria". Whether they are one word is not
 * known, so it is not written.
 */
internal class LineWords(
    val all: Set<String>,
    val ofThing: Set<String>,
    val pointing: Set<String>,
    val alike: Set<Pair<String, String>>
) {
    /** The words of the thing it writes or may write in another form: enough to offer the line, not to settle it. */
    val mentioned: Set<String> = ofThing + alike.map { (said, _) -> said }

    /**
     * Whether it writes every pointer [other] does, and more. One name outweighs any number of plain words: for "Ana's
     * boiler repair invoice", a line of Ana's alone points past one that writes the other three.
     */
    fun pointsPast(other: LineWords): Boolean =
        pointing.size > other.pointing.size && pointing.containsAll(other.pointing)
}
