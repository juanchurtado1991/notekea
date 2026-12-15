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
     * write_note for a text the task gives after a blank line (an answer kept, a text pasted): "ok save that" under
     * the overview was written again and cut off halfway (held-out 12, batch 20f). Dictated lines are not held.
     */
    fun givenRewritten(task: String, step: PlannedStep): String? {
        val request = task
            .substringBefore(delimiter = PastedText.ASKED_BACK)
            .substringBefore(delimiter = PastedText.GOES_ON)
            .trim()

        if ("\n\n" !in request || PastedText.of(request = task) == null) return null

        return "The task gives the note's text, under its first line: call create_note with the note's title, and " +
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

    /** append for a task the task asks to add: a line of text is no task. */
    fun taskAppended(task: String, step: PlannedStep): String? =
        if (ADDS_TASK.containsMatchIn(input = task.lowercase()) && step[ActionField.TEXT] != null) {
            "append adds text, and the task asks for a task: call add_task with the note and the task's text."
        } else {
            null
        }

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

    /** complete_task where nothing is asked to be done: a status set or a task added. */
    fun doneUnasked(task: String, step: PlannedStep): String? {
        val words = task.lowercase()

        return when {
            STATUS.containsMatchIn(input = words) ->
                "complete_task marks a task done, and the task asks for a property: call set_property with " +
                    "the note, the property and its value."

            !DONE.containsMatchIn(input = words) ->
                "complete_task marks a task done, and the task does not ask that: add_task adds a task, " +
                    "set_property sets a property."

            else -> null
        }.takeIf {
            step[ActionField.NOTE] != null
        }
    }

    /**
     * set_property with the value a task tags with: "tag the notes that have a status property with tracked" had
     * both models set status to tracked on every project (the loop's fifth run).
     */
    fun tagAsProperty(task: String, step: PlannedStep): String? {
        val words = task.lowercase()
        val value = step[ActionField.VALUE]?.lowercase()?.removePrefix(prefix = "#") ?: return null

        val isTagged = TAGS.containsMatchIn(input = words) && Regex.escape(value).let {
            Regex(pattern = "\\b(with|con) #?$it\\b").containsMatchIn(input = words)
        }

        return if (isTagged) {
            "set_property sets a property, and the task tags with \"$value\": call add_tag with the notes and " +
                "that tag."
        } else {
            null
        }
    }

    /**
     * add_task where the task names another change and no task: "tag the notes about my home renovation" got "Task to
     * tag home renovation notes" added to one of them, and four more like it (the loop's seventh run). Every time.
     */
    fun taskUnasked(task: String, step: PlannedStep): String? {
        val text = step[ActionField.TEXT] ?: return null

        // The task's own words: "add 'set up the router' to Home" names no change in what it quotes (T12).
        val words = QUOTED.replace(
            input = task.lowercase(),
            replacement = " "
        )

        // The task adds the very text the call adds, whatever it names: "Add pay the property tax to Finances".
        val isWritten = WRITES_TASK.containsMatchIn(input = textMarked(words = words, text = text))

        val isAdded =
            ADDS_TO.containsMatchIn(input = words) && !ADDS_OTHER.containsMatchIn(input = words)

        val isAsked =
            ASKS_TASK.containsMatchIn(input = words) ||
                isAdded ||
                isWritten

        val isUnasked = OTHER_CHANGE.containsMatchIn(input = words) && !isAsked

        return if (isUnasked) {
            "The task asks for no task, and nothing it does not ask for is added. When the proposal holds " +
                "what the task asks, call propose now."
        } else {
            null
        }
    }

    // [words] with the task's [text], where they write it whole (its accents and case aside), as [TEXT_MARK].
    private fun textMarked(words: String, text: String): String {
        val written = TextFolder
            .fold(text = text)
            .split(NOT_WORD)
            .filter { it.isNotEmpty() }

        if (written.isEmpty()) return words

        val spelled = written.joinToString(separator = "[^\\p{L}\\p{N}]+") { Regex.escape(it) }
        val found = Regex(pattern = "(?<![\\p{L}\\p{N}])$spelled(?![\\p{L}\\p{N}])")

        // Folded one character for one, so a span of the folded words is the same span of [words].
        val span = found.find(input = TextFolder.fold(text = words))?.range ?: return words
        return words.replaceRange(range = span, replacement = " $TEXT_MARK ")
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

    private val ASKS_TASK = Regex(
        pattern = "\\b(task|tasks|to-?do|to-?dos|remind|reminder|tarea|tareas|pendiente|pendientes|recuérdame|" +
            "recuerdame|recordatorio)\\b"
    )

    // A span the task quotes: "…", “…”, «…», or '…' opened after a space (not the one in "don't").
    private val QUOTED = Regex(pattern = "\"[^\"]*\"|“[^”]*”|«[^»]*»|(?:^|(?<=\\s))'[^']*'")

    // "add X to Home", "pon X en mi lista": something put into a note, a task unless it is a tag or a property.
    private const val ADDS = "add|put|añade|agrega|pon"
    private const val INTO = "to|a|al|en"
    private val ADDS_TO = Regex(pattern = "\\b($ADDS)\\b.*\\b($INTO)\\b")

    // The call's text put into a note by the task, whole: "add {text} to Finances".
    private const val TEXT_MARK = "\u2063"
    private val WRITES_TASK = Regex(pattern = "\\b($ADDS)\\s+$TEXT_MARK\\s+($INTO)\\b")
    private val ADDS_OTHER =
        Regex(pattern = "\\b(tag|tags|etiqueta|etiquetas|property|propiedad|link|enlace|text|texto)\\b")

    private val OTHER_CHANGE = Regex(
        pattern = "\\b(tag|tags|etiqueta|etiquetas|etiquetar|etiquétalas|etiquetalas|etiquétalos|move|mueve|mover|" +
            "rename|renombra|renombrar|set|property|propiedad|link|enlaza|enlazar)\\b"
    )

    private val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")
    private val WRITTEN_WORD = Regex(pattern = "[\\p{L}\\p{N}]+")

    private val TAGS =
        Regex(pattern = "\\b(tag|tags|etiqueta|etiquetas|etiquétalas|etiquetalas|etiquetar)\\b")

    // "a note X with…", "listing…", "Lisbon plan: the places…", "con las recetas…".
    private val HOLDS = Regex(pattern = "\\b(with|listing|holding|con|listando|que tenga)\\b|\\w: ")
    private val ADDS_TASK =
        Regex(pattern = "\\b(add|put|añade|agrega|pon)\\b.*\\b(task|tarea|to-?do)\\b")
    private val STATUS =
        Regex(pattern = "\\b(status|estado|property|propiedad|priority|prioridad)\\b")
    private val DONE = Regex(
        pattern = "\\b(done|complete|completed|finish|finished|check off|tick|hecha|hecho|completa|termina|" +
            "terminada|marca)\\b"
    )
}
