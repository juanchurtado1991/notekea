package app.notekea.feature.chat.domain.understand

import app.notekea.feature.chat.domain.actions.ActionStep

data class Asked(
    val web: String,
    val changes: Set<AskedChange>,
    val short: String = "",
    // Empty when no words name a day; null when the words given are not the message's.
    val time: String? = "",
    val timed: String? = time,
    val place: String = "",
    val earlier: Set<AskedChange> = emptySet(),
    val newest: Set<AskedChange> = changes,
    val isMade: Boolean = false
) {
    val isWeb: Boolean = web.isNotEmpty()

    val touchesNotes: Boolean = changes.any { it != AskedChange.NEW_NOTE }

    val isToAdd: Boolean = changes.any { it in ADDED }

    val owed: Set<AskedChange> = if (isMade) newest else changes + earlier

    fun after(done: List<ActionStep>, waiting: List<ActionStep> = emptyList()): Asked = copy(
        earlier = if (done.isEmpty()) earlier else emptySet(),
        isMade = done.isNotEmpty() || waiting.isNotEmpty()
    )

    val writes: Writes = writtenBy(changes)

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
