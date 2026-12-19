package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the model is given to write a note's body for an action (3.9): the request, what to write, and the notes to
 * write it from, if any; the length asked for grows with the notes read ([wordsFor]), so a summary of 30 notes is
 * longer than one of 3, never endless.
 */
object WritePrompt {
    /**
     * The Markdown the editor draws, the formatting toolbar's, so a written note reads like one a person made with it;
     * the shape follows the content (steps numbered, a comparison as a table), never every format at once.
     */
    const val FORMATTING =
        "Format it with the Markdown the app draws, choosing what fits the content: ## and ### headings, **bold** " +
            "for key words, *italic*, - bulleted lists, 1. numbered lists for steps, - [ ] tasks for things to do, " +
            "> quotes, callouts like > [!note] or > [!tip] for what stands out, | tables | for comparisons and data, " +
            "[[Note name]] links to notes of the vault and #tags. Do not use every format at once."

    /** The line before the part of a note that the notes do not hold, which the request asked for. */
    const val GENERAL_MARK = "@@general@@"

    // Only for notes of the vault, never pages: notes about something else are no note of it ("el origen de las
    // especies" written from notes about Qwen, the developer, 2026-12-14), and what they lack may be the model's,
    // marked ([GENERAL_MARK]). A page was fetched for the request: told it may refuse, the writer refused a flights
    // page asked to be kept (suite3 web 4, batch 20a).
    private const val GENERAL =
        " When the notes say nothing of what the request is about, reply exactly ${AnswerPrompt.NOT_FOUND} and " +
            "nothing else. Only what the request itself asks for and the notes lack (an ingredient, a step) may " +
            "be added from what you know, at the very end, after a line with $GENERAL_MARK alone, once."

    // A request that lists what its note holds is its first source: "creame una receta de guacamole: 3 aguacates…" was
    // not found in six other recipes (practice 11, 2026-12-15).
    private const val GIVEN =
        " The request itself lists what the note holds: write all of it, whatever the notes say. Only what it asks " +
            "for and neither it nor the notes say (a step) may be added from what you know, at the very end, after " +
            "a line with $GENERAL_MARK alone, once."

    // Two things or more listed after a colon, on its line.
    private val LISTS = Regex(pattern = "\\p{L}: *[^:\\n]+[,;][^:\\n]+")

    private const val FROM_NOTES =
        "You write the body of a Markdown note for a notes app, in the language of the request. Use only what the " +
            "notes below say; never invent: every fact, name, number and table row comes from them, never an " +
            "example or a row to fill in later, and never tell the reader to read the document themselves. What " +
            "the notes do not say, leave out.%g Write what the request asks for and little else: a " +
            "table asked for is the note, with at most two sentences before it. Write about %d words, with short headings and lists where they help, " +
            "in your own words (do not paste whole paragraphs). After each point, name the note or page it comes " +
            "from as its heading links it, like [[Note name]] or [site](https://…). Do not write a title. " +
            "$FORMATTING"

    private const val FROM_REQUEST =
        "You write the body of a Markdown note for a notes app, in the language of the request: useful, concrete " +
            "and well organized. Write at most %d words. Do not write a title. $FORMATTING"

    private const val DIGEST =
        "Write, as a short list, what this part of the note says that matters for the request, in the language of " +
            "the request. Keep names, numbers, dates and conditions; add nothing it does not say."

    private const val CHARS_A_WORD = 6
    private const val LEAST_WORDS = 60
    private const val BASE_WORDS = 120
    private const val WORDS_PER_NOTE = 20
    private const val CHARS_PER_WORD = 40
    private const val MAX_WORDS = 600
    private const val FREE_WORDS = 250

    /** What was wrong with a body: placeholders in place of the notes' content. */
    const val PLACEHOLDERS = "Your text held placeholders or examples to replace."

    /** What was wrong with a body: these figures, which the notes do not write. */
    const val FIGURES = "Your text held figures the notes do not write: "

    /** Said when a body's last check found a [problem], before it is written again. */
    fun again(problem: String): ChatMessage = ChatMessage(
        role = ChatRole.USER,
        text = "$problem Write it again with only what the notes above say, each point and figure taken from " +
            "them; leave out what they do not say."
    )

    /**
     * How long a note written from [notes] notes of [chars] characters should be: 120 words, 20 more per note and
     * one more per [CHARS_PER_WORD] characters read, at most 600.
     */
    fun wordsFor(
        notes: Int,
        chars: Int = 0
    ): Int = (BASE_WORDS + WORDS_PER_NOTE * notes + chars / CHARS_PER_WORD)
        .coerceAtMost(maximumValue = MAX_WORDS)

    /**
     * The length a note of at most [words] is asked for when what it is written from holds [chars] characters: no
     * more words than they are, [LEAST_WORDS] at least, as one asked for 240 of five notes of twelve words each
     * filled them with what none says ("meetings are necessary for coordination", the first batch's 2, 2026-12-16).
     */
    fun askedFor(words: Int, chars: Int): Int = (chars / CHARS_A_WORD)
        .coerceAtLeast(minimumValue = LEAST_WORDS)
        .coerceAtMost(maximumValue = words)

    /** A body written from [sources] (each as the note cites it, a note or a page, and its text or digest). */
    fun fromNotes(
        request: String,
        what: String,
        sources: List<Pair<String, String>>,
        words: Int = wordsFor(notes = sources.size),
        isGeneral: Boolean = false
    ): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = FROM_NOTES
                .replace("%d", words.toString())
                .replace("%g", generalOf(request = request, isGeneral = isGeneral))
        ),
        ChatMessage(
            role = ChatRole.USER,
            text = "Request: $request\nWhat to write: $what\n\nNotes:\n" +
                sources.joinToString(separator = "\n\n") { (cited, text) -> "### $cited\n$text" }
        )
    )

    // What the writer is told of what the notes lack: nothing when it writes from pages.
    private fun generalOf(request: String, isGeneral: Boolean): String = when {
        !isGeneral -> ""
        LISTS.containsMatchIn(input = PastedText.wordsOf(request = request)) -> GIVEN
        else -> GENERAL
    }

    /** A body written from the request alone (a note "with a simple recipe"). */
    fun fromRequest(request: String, what: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = FROM_REQUEST.replace("%d", FREE_WORDS.toString())
        ),
        ChatMessage(role = ChatRole.USER, text = "Request: $request\nWhat to write: $what")
    )

    /** A short digest of one note, when the notes together are too long to be read at once. */
    fun digest(request: String, name: String, text: String): List<ChatMessage> = listOf(
        ChatMessage(role = ChatRole.SYSTEM, text = DIGEST),
        ChatMessage(role = ChatRole.USER, text = "Request: $request\n\n### $name\n$text")
    )
}
