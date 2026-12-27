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
    // The words of the newest message that name a day or a period, and those of every message of the request.
    val time: String = "",
    val timed: String = time,
    // The words that name the note, list or folder to change, or where something is to be put.
    val place: String = "",
    // What the messages before the newest that asks for changes asked done, and it does not.
    val earlier: Set<AskedChange> = emptySet()
) {
    val isWeb: Boolean = web.isNotEmpty()
    val isTimed: Boolean = timed.isNotEmpty()

    /** Whether it asks for a change to a note there is. */
    val touchesNotes: Boolean = changes.any { it != AskedChange.NEW_NOTE }

    /** Whether it asks for something a note does not write yet, text or a task: no line there is the one it means. */
    val isToAdd: Boolean = changes.any { it == AskedChange.ADD_TEXT || it == AskedChange.ADD_TASK }

    /** The reading once the changes [done] of the messages before are made: what those asked is not asked again. */
    fun after(done: List<ActionStep>): Asked = if (done.isEmpty()) this else copy(earlier = emptySet())

    /** What it asks written in the notes: a note to tag, link, move, rename or delete has nothing written in it. */
    val writes: Writes = when {
        AskedChange.NEW_NOTE in changes -> Writes.NEW_NOTE
        changes.any { it.isWritten } -> Writes.IN_A_NOTE
        else -> Writes.NOTHING
    }
}
