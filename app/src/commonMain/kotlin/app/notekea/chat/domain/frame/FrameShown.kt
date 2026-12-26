package app.notekea.chat.domain.frame

/**
 * What the frame's model is shown for one question, the notes by number (N1, N2…), the grammar that lets it name
 * only those or one of [extra], and its reply read back.
 */
internal class FrameShown(
    private val notes: List<FrameCandidates.Candidate>,
    private val extra: List<String>
) {
    /** The notes with their first line and the lines that write the task's words. */
    val text: String = notesText()

    private val ids = (1..notes.size).map { "\"$NOTE_ID$it\"" }

    fun schema(): String = pickSchemaOf(ids + extra.map { "\"$it\"" })

    /** Several notes, as a list: every one the task names. */
    fun listSchema(): String {
        val all = ids.joinToString(",")

        return "{\"type\":\"object\",\"properties\":{\"$PICKS\":{\"type\":\"array\",\"items\":{\"enum\":[$all]}}}," +
            "\"required\":[\"$PICKS\"]}"
    }

    /** The note picked; null for one of [extra] or a reply that names none. */
    fun noteOf(fields: Map<String, String>): FrameCandidates.Candidate? = noteAt(fields[PICK].orEmpty())

    fun notesOf(fields: Map<String, String>): List<FrameCandidates.Candidate> = fields[PICKS]
        .orEmpty()
        .lines()
        .mapNotNull { noteAt(it.trim()) }
        .distinct()

    private fun notesText(): String = "Notes:\n" + notes
        .mapIndexed { at, note ->
            val talked = if (note.isTalkedAbout) " $TALKED_ABOUT" else ""

            val gist = note
                .gist
                .takeIf { it.isNotEmpty() }
                ?.let { " — $it" }
                .orEmpty()

            val lines = note.lines.joinToString("") { "\n    | $it" }

            "$NOTE_ID${at + 1} ${note.path.value}$talked$gist$lines"
        }.joinToString("\n") + talkedText()

    // Said only when a note is marked: every other question is shown as before.
    private fun talkedText(): String = if (notes.any { it.isTalkedAbout }) {
        "\n$TALKED_ABOUT_MEANS"
    } else {
        ""
    }

    private fun noteAt(id: String): FrameCandidates.Candidate? = id
        .takeIf { it.startsWith(NOTE_ID) }
        ?.removePrefix(prefix = NOTE_ID)
        ?.toIntOrNull()
        ?.let { notes.getOrNull(it - 1) }

    companion object {
        const val PICK = "pick"
        private const val PICKS = "picks"
        private const val NOTE_ID = "N"
        private const val TALKED_ABOUT = "(talked about)"

        /** The grammar of a reply that picks one of [ids], each in its quotes. */
        fun pickSchemaOf(ids: List<String>): String =
            "{\"type\":\"object\",\"properties\":{\"$PICK\":{\"enum\":[${ids.joinToString(",")}]}}," +
                "\"required\":[\"$PICK\"]}"

        private const val TALKED_ABOUT_MEANS =
            "A note marked $TALKED_ABOUT is open, or the chat's last answer wrote, changed or cited it: a request " +
                "that says this note or that note, with no name, means it."
    }
}
