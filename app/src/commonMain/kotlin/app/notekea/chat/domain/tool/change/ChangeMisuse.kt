package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.plan.UrlsNamed
import app.notekea.core.notes.domain.TextFolder

/**
 * A change tool called for what another one does, read from the task's words (`docs/agent-loop.md`, "Why the loop
 * fails"): what to call instead, told once, or null when the call fits the task.
 */
internal object ChangeMisuse {
    /** create_note for a note the task says what to hold: it would be made empty. */
    fun emptyNote(task: String, step: PlannedStep): String? {
        // The text the task gives the note goes in it with create_note (`PastedText`): nothing else to read.
        val isFilled =
            HOLDS.containsMatchIn(input = task.lowercase()) &&
                step[ActionField.TEMPLATE] == null &&
                PastedText.of(request = task) == null

        return if (isFilled) {
            "create_note makes an empty note, and the task says what the note holds. Read the notes it is " +
                "written from, then call write_note with them; create_note only for a note left empty."
        } else {
            null
        }
    }

    /**
     * write_note for an answer the person asks to keep ([PastedText.KEPT]): "ok save that" under the overview was
     * written again from Home and cut off halfway (held-out 12, batch 20f). A file or a page given may be written from.
     */
    fun givenRewritten(task: String, step: PlannedStep): String? {
        if (PastedText.KEPT !in task) return null

        return "The task gives the note's text, the answer to keep: call create_note with the note's title, and " +
            "the app keeps that text as written. write_note writes from notes, never the text the task gives."
    }

    /** create_folder with a name the task does not write: the person names it, not the model. */
    fun folderUnnamed(task: String, step: PlannedStep): String? {
        val name = step[ActionField.FOLDER] ?: return null
        if (isWritten(value = name, task = task)) return null
        return "The task does not name the folder. Ask the person for its name with ask_user."
    }

    /**
     * make_cards with neither a note nor a folder, nothing to make them from; or of a folder the task does not name,
     * which the person names.
     */
    fun cardsUnasked(task: String, step: PlannedStep): String? {
        val isNamed =
            step[ActionField.NOTE] != null ||
                step[ActionField.FOLDER] != null ||
                step.notes.isNotEmpty()

        if (!isNamed) return "make_cards needs the note to make them from, or the folder for each of its notes."
        return folderUnnamed(task = task, step = step)
    }

    /**
     * Whether every word of [value] is a word of [task]'s own, accents aside: a name the person wrote, not one made up
     * nor one of the text pasted in it (the E4B's cards in a folder named after the attached file's title).
     */
    fun isWritten(value: String, task: String): Boolean {
        val written = wordsOf(text = PastedText.wordsOf(request = task)).toSet()
        val words = wordsOf(text = value)
        return words.isNotEmpty() && written.containsAll(elements = words)
    }

    /**
     * Whether the task names [value] as a place, its words written once more than the new note's [title] writes them:
     * "a new note called Focus" names no folder "Focus" (a fresh batch, 2026-12-13).
     */
    fun isPlaceWritten(value: String, task: String, title: String?): Boolean {
        val written = wordsOf(text = PastedText.wordsOf(request = task))
        val named = wordsOf(text = title.orEmpty())

        // The title's words, whole and in their order, taken out once: "Art" is not the "art" of "Start".
        val at = written
            .windowed(size = named.size.coerceAtLeast(minimumValue = 1))
            .indexOf(element = named)

        val said = if (named.isEmpty() || at < 0) {
            written
        } else {
            written.take(n = at) + written.drop(n = at + named.size)
        }

        val words = wordsOf(text = value)
        return words.isNotEmpty() && said.containsAll(elements = words)
    }

    private fun wordsOf(text: String): List<String> = WRITTEN_WORD
        .findAll(input = TextFolder.fold(text = text))
        .map { it.value }
        .toList()

    /**
     * clip of an address the task does not write: a page is clipped only from one the person wrote (`GUIDELINES.md`
     * §13), so its card would ask for it. "si, guárdalo" under flight prices clipped the page read, and the card
     * failed with no address (suite3 web 4, the 12B at 4 bits, batch 18n).
     */
    fun unwrittenClipped(task: String, step: PlannedStep): String? {
        // Any address the task writes stands for the clip's, written a little otherwise ("…/a/" for "…/a").
        val isWritten = UrlsNamed.writtenIn(text = task).isNotEmpty()
        if (step[ActionField.URL] == null || isWritten) return null

        return "clip saves an address the task writes, and the task writes none: to keep what a page read said, " +
            "call write_note with the page's address in notes, a title of its own and text, what the note holds."
    }

    /**
     * The tag the task itself writes (tag … with X, etiqueta con X, tag it as X), as written; null when it leaves
     * the word to the model. The loop's eighth run refused "travel" for "con viaje" ten times in a row: the tag is
     * the task's, so it is used, not argued over.
     */
    fun tagNamed(task: String): String? {
        if (!TAGS.containsMatchIn(input = task.lowercase())) return null

        val named = TAG_AS.find(input = task) ?: TAG_NAMED.findAll(input = task).lastOrNull()

        return named
            ?.groupValues
            ?.get(index = 1)
            ?.takeIf {
                it.lowercase() !in NO_TAG
            }
    }

    private val TAG_NAMED = Regex(
        pattern = "\\b(?:with|con)\\s+#?([\\p{L}\\p{N}_/-]+)",
        option = RegexOption.IGNORE_CASE
    )

    private val TAG_AS = Regex(
        pattern = "\\b(?:as|como)\\s+#?([\\p{L}\\p{N}_/-]+)",
        option = RegexOption.IGNORE_CASE
    )

    // A word after "with" that is no tag: "with my sister", "with the open tasks", "as I asked".
    private val NO_TAG = setOf(
        "the", "a", "an", "my", "its", "their", "that", "this", "those", "open", "i", "you", "it", "tasks",
        "el", "la", "los", "las", "un", "una", "mi", "mis", "su", "sus", "ese", "esa", "tareas"
    )

    private val WRITTEN_WORD = Regex(pattern = "[\\p{L}\\p{N}]+")

    private val TAGS =
        Regex(pattern = "\\b(tag|tags|etiqueta|etiquetas|etiquétalas|etiquetalas|etiquetar)\\b")

    // "a note X with…", "listing…", "Lisbon plan: the places…", "con las recetas…".
    private val HOLDS = Regex(pattern = "\\b(with|listing|holding|con|listando|que tenga)\\b|\\w: ")
}
