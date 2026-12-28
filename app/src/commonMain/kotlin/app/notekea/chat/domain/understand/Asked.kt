package app.notekea.chat.domain.understand

import app.notekea.chat.domain.actions.ActionStep

/**
 * What a request asks for, as the model read it ([RequestReader]) in any language: the person's words asking for the
 * web ([web]) or a short answer ([short]), empty when none, and the [changes] asked to the notes.
 */
data class Asked(
    val web: String,
    val changes: Set<AskedChange>,
    val short: String = "",
    // The words of the newest message that name a day or a period, and those of every message of the request; "" when
    // none do, null when the words given are not the message's.
    val time: String? = "",
    val timed: String? = time,
    // The words that name the note, list or folder to change, or where something is to be put.
    val place: String = "",
    // What the messages before the newest that asks for changes asked done, and it does not.
    val earlier: Set<AskedChange> = emptySet(),
    // The changes the newest message asks itself: none for one that only goes on ("gracias!!").
    val newest: Set<AskedChange> = changes,
    // Whether what the messages before asked is made, or on the card still waiting.
    val isMade: Boolean = false
) {
    val isWeb: Boolean = web.isNotEmpty()
    val isTimed: Boolean = !timed.isNullOrEmpty()

    /** Whether it asks for a change to a note there is. */
    val touchesNotes: Boolean = changes.any { it != AskedChange.NEW_NOTE }

    /** Whether it asks for something a note does not write yet, text or a task: no line there is the one it means. */
    val isToAdd: Boolean = changes.any { it in ADDED }

    /** The changes still to be made: those the newest message asks, and those asked before it and not made yet. */
    val owed: Set<AskedChange> = if (isMade) newest else changes + earlier

    /**
     * The reading once the changes [done] of the messages before are made: what those asked is not asked again. Those
     * [waiting] on a card are not owed either, though the card in its place may carry them.
     */
    fun after(done: List<ActionStep>, waiting: List<ActionStep> = emptyList()): Asked = copy(
        earlier = if (done.isEmpty()) earlier else emptySet(),
        isMade = done.isNotEmpty() || waiting.isNotEmpty()
    )

    /** What it asks written in the notes: a note to tag, link, move, rename or delete has nothing written in it. */
    val writes: Writes = writtenBy(changes)

    /** What of it is still to be written ([owed]). */
    val owes: Writes = writtenBy(owed)

    private fun writtenBy(changes: Set<AskedChange>): Writes = when {
        AskedChange.NEW_NOTE in changes -> Writes.NEW_NOTE
        changes.any { it.isWritten } -> Writes.IN_A_NOTE
        else -> Writes.NOTHING
    }

    private companion object {
        val ADDED = setOf(AskedChange.ADD_TEXT, AskedChange.ADD_TASK, AskedChange.REMINDER)
    }
}
