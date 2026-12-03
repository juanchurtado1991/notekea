package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.plan.UrlsNamed

/**
 * What a request asks of the web by what it writes (`docs/agent-web.md`): the pages whose address it writes, and
 * whether it asks for a note, so a note written from the web is not left as an answer.
 */
internal object WebAsked {
    // A note asked for: "write a note", "make detailed notes of", "add it to my trip note", "hazme una nota", "guarda
    // esta página como nota", "add them to my reading list".
    private val NOTE_ASKED = Regex(
        pattern = "\\b(make|write|take|save|keep|turn|add|put|haz|hazme|hacer|guarda|guardar|agrega|agregar|añade|" +
            "añadir|crea|crear|escribe|pon)\\b[^.?!\\n]{0,80}\\b(notes?|notas?|reading list|lista de lectura)\\b",
        option = RegexOption.IGNORE_CASE
    )

    /** Whether [task] asks for a note to be written or added to, not only for an answer. */
    fun isNoteAsked(task: String): Boolean = NOTE_ASKED.containsMatchIn(
        input = task.replace(regex = ADDRESS, replacement = "the page")
    )

    // An address's dots would end the sentence the note is asked for in: "add what https://a.org/b says to my note".
    private val ADDRESS = Regex(pattern = "https?://\\S+")

    /** The pages [task] writes the address of. */
    fun pagesOf(task: String): List<String> = UrlsNamed.writtenIn(text = task)

    /**
     * Whether [task] asks for a note and writes one page in its own words: "save <address> as a note". The pages
     * listed alone under a request are not its words: the person ticked them among the sources a search found.
     */
    fun isPageKept(task: String): Boolean {
        val own = task
            .lines()
            .filterNot { isListed(line = it) }
            .flatMap { UrlsNamed.writtenIn(text = it) }

        return own.size == 1 && isNoteAsked(task = task)
    }

    // A line that is an address and nothing else.
    private fun isListed(line: String): Boolean =
        UrlsNamed.writtenIn(text = line).singleOrNull() == line.trim()
}
