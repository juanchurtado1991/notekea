package app.notekea.chat.domain.loop.route

/**
 * What a request asks for, as the model read it ([RequestReader]), in whatever language it is written: the words that
 * ask for the web ([web]) and that say how short its answer must be ([short]), the person's own or empty when none do,
 * and what it asks done to the notes ([changes]).
 */
data class Asked(
    val web: String,
    val changes: Set<AskedChange>,
    val short: String = "",
    // The words of the newest message that name a day or a period, and whether any message of the request has some.
    val time: String = "",
    val isTimed: Boolean = time.isNotEmpty(),
    // The words that name the note, list or folder to change, or where something is to be put.
    val place: String = "",
    // What every message of the request asks done: a later one ("and tag it travel") goes on with the card before.
    val everyChange: Set<AskedChange> = changes
) {
    val isWeb: Boolean = web.isNotEmpty()

    /**
     * What it asks written in the notes, by the newest message that asks for changes, else by those before: a note to
     * tag, link, move, rename or delete has nothing written in it.
     */
    val writes: Writes = writesOf(changes = changes)
        .takeIf { it != Writes.NOTHING }
        ?: writesOf(changes = everyChange)

    private fun writesOf(changes: Set<AskedChange>): Writes = when {
        AskedChange.NEW_NOTE in changes -> Writes.NEW_NOTE
        changes.any { it.isWritten } -> Writes.IN_A_NOTE
        else -> Writes.NOTHING
    }
}
