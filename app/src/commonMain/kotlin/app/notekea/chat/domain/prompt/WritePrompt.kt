package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.SourceMarks
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** Prompt to write a note's body for an action; the length asked for grows with the notes read ([wordsFor]). */
object WritePrompt {
    /** The Markdown the editor draws; the shape follows the content, never every format at once. */
    const val FORMATTING =
        "Format it with the Markdown the app draws, choosing what fits the content: ## and ### headings, **bold** " +
            "for key words, *italic*, - bulleted lists, 1. numbered lists for steps, - [ ] tasks for things to do, " +
            "> quotes, callouts like > [!note] or > [!tip] for what stands out, | tables | for comparisons and data, " +
            "[[Note name]] links to notes of the vault and #tags. Do not use every format at once."

    /** The line before the part of a note the request asked for that the notes do not hold. */
    const val GENERAL_MARK = "@@general@@"

    // Only for notes of the vault, never pages: notes about something else are no note of it ("el origen de las
    // especies" is not written from notes about Qwen), and what they lack may be the model's, marked
    // ([GENERAL_MARK]). A page was fetched for the request: told it may refuse, the writer would refuse a page asked
    // to be kept.
    private const val GENERAL =
        " When the notes say nothing of what the request is about, reply exactly ${AnswerPrompt.NOT_FOUND} and " +
            "nothing else. Only what the request itself asks for and the notes lack (an ingredient, a step) may " +
            "be added from what you know, at the very end, after a line with $GENERAL_MARK alone, once."

    // A request that lists what its note holds is its first source: "creame una receta de guacamole: 3 aguacates…" is
    // written whatever the other recipes say.
    private const val GIVEN =
        " The request itself lists what the note holds: write all of it, whatever the notes say. Only what it asks " +
            "for and neither it nor the notes say (a step) may be added from what you know, at the very end, after " +
            "a line with $GENERAL_MARK alone, once."

    // Two things or more listed after a colon, on its line.
    private val LISTS = Regex("\\p{L}: *[^:\\n]+[,;][^:\\n]+")

    private const val FROM_NOTES =
        "You write the body of a Markdown note for a notes app, in the language of the request. Use only what the " +
            "notes below say; never invent: every fact, name, number and table row comes from them, never an " +
            "example or a row to fill in later, and never tell the reader to read the document themselves. What " +
            "the notes do not say, leave out.%g Write what the request asks for and little else: a " +
            "table asked for is the note, with at most two sentences before it. Write about %d words, with short " +
            "headings and lists where they help, " +
            "in your own words (do not paste whole paragraphs).%c Do not write a title. " +
            "$FORMATTING"

    // Of one source the code writes where it is from, so nothing is asked.
    private const val CITED =
        " After each point, write the number of the note or page it comes from, like [@2] or [@1][@3]."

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

    const val PLACEHOLDERS = "Your text held placeholders or examples to replace."

    const val FIGURES = "Your text held figures the notes do not write: "

    /** Said when a body's last check found a [problem], before it is written again. */
    fun again(problem: String): ChatMessage = ChatMessage(
        ChatRole.USER,
        "$problem Write it again with only what the notes above say, each point and figure taken from " +
            "them; leave out what they do not say."
    )

    /** Words asked for a note written from [notes] notes of [chars] characters; grows with both, up to [MAX_WORDS]. */
    fun wordsFor(
        notes: Int,
        chars: Int = 0
    ): Int = (BASE_WORDS + WORDS_PER_NOTE * notes + chars / CHARS_PER_WORD)
        .coerceAtMost(MAX_WORDS)

    /**
     * Caps [words] at what the sources hold ([LEAST_WORDS] at least): asked for more, the model fills the note with
     * what no source says.
     */
    fun askedFor(words: Int, chars: Int): Int = (chars / CHARS_A_WORD)
        .coerceAtLeast(minimumValue = LEAST_WORDS)
        .coerceAtMost(words)

    /** A body written from [sources], each by its name with its text or digest, numbered when they are several. */
    fun fromNotes(
        request: TurnTask,
        what: String,
        sources: List<Pair<String, String>>,
        words: Int = wordsFor(sources.size),
        isGeneral: Boolean = false
    ): List<ChatMessage> {
        val isNumbered = sources.isNotEmpty()

        val given = sources.mapIndexed { index, (name, text) ->
            val heading = if (isNumbered) "${SourceMarks.of(index + 1)} $name" else name
            "### $heading\n$text"
        }

        return listOf(
            ChatMessage(
                ChatRole.SYSTEM,
                FROM_NOTES
                    .replace("%d", words.toString())
                    .replace("%g", generalOf(request, isGeneral))
                    .replace("%c", if (isNumbered) CITED else "")
            ),
            ChatMessage(
                ChatRole.USER,
                "Request: ${request.text}\nWhat to write: $what\n\nNotes:\n${given.joinToString("\n\n")}"
            )
        )
    }

    // What the writer is told of what the notes lack: nothing when it writes from pages.
    private fun generalOf(request: TurnTask, isGeneral: Boolean): String = when {
        !isGeneral -> ""
        LISTS.containsMatchIn(request.words) -> GIVEN
        else -> GENERAL
    }

    /** A body written from the request alone (a note "with a simple recipe"). */
    fun fromRequest(request: String, what: String): List<ChatMessage> = listOf(
        ChatMessage(
            ChatRole.SYSTEM,
            FROM_REQUEST.replace("%d", FREE_WORDS.toString())
        ),
        ChatMessage(ChatRole.USER, "Request: $request\nWhat to write: $what")
    )

    /** A short digest of one note, when the notes together are too long to be read at once. */
    fun digest(request: String, name: String, text: String): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.SYSTEM, DIGEST),
        ChatMessage(ChatRole.USER, "Request: $request\n\n### $name\n$text")
    )
}
