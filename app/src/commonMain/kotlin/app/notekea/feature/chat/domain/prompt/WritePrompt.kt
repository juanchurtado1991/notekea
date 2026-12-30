package app.notekea.feature.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.feature.chat.domain.turn.TurnTask

object WritePrompt {
    const val FORMATTING =
        "Format it with the Markdown the app draws, choosing what fits the content: ## and ### headings, **bold** " +
            "for key words, *italic*, - bulleted lists, 1. numbered lists for steps, - [ ] tasks for things to do, " +
            "> quotes, callouts like > [!note] or > [!tip] for what stands out, | tables | for comparisons and data, " +
            "[[Note name]] links to notes of the vault and #tags. Do not use every format at once."

    const val GENERAL_MARK = "@@general@@"

    private const val GENERAL =
        " What the request itself gives for the note (its items, its facts) is written whole, whatever the notes " +
            "say. When neither it nor the notes say anything of what the note is about, reply exactly " +
            "${AnswerPrompt.NOT_FOUND} and nothing else. Only what the request asks for and neither holds (a step) " +
            "may be added from what you know, at the very end, after a line with $GENERAL_MARK alone, once."

    private const val FROM_NOTES =
        "You write the body of a Markdown note for a notes app, in the language of the request. Use only what the " +
            "notes below say; never invent: every fact, name, number and table row comes from them, never an " +
            "example or a row to fill in later, and never tell the reader to read the document themselves. What " +
            "the notes do not say, leave out.%g Write what the request asks for and little else: a " +
            "table asked for is the note, with at most two sentences before it. Write about %d words, with short " +
            "headings and lists where they help, " +
            "in your own words (do not paste whole paragraphs). After each point, name the note or page it comes " +
            "from as its heading links it, like [[Note name]] or [${AnswerLinks.LABEL}](https://…). " +
            "Do not write a title. $FORMATTING"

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

    fun again(problem: String): ChatMessage = ChatMessage(
        ChatRole.USER,
        "$problem Write it again with only what the notes above say, each point and figure taken from " +
            "them; leave out what they do not say."
    )

    fun wordsFor(notes: Int, chars: Int = 0): Int = (BASE_WORDS + WORDS_PER_NOTE * notes + chars / CHARS_PER_WORD)
        .coerceAtMost(MAX_WORDS)

    fun askedFor(words: Int, chars: Int): Int = (chars / CHARS_A_WORD)
        .coerceAtLeast(minimumValue = LEAST_WORDS)
        .coerceAtMost(words)

    fun fromNotes(
        request: TurnTask,
        what: String,
        sources: List<Pair<String, String>>,
        words: Int = wordsFor(sources.size),
        isGeneral: Boolean = false
    ): List<ChatMessage> = listOf(
        ChatMessage(
            ChatRole.SYSTEM,
            FROM_NOTES
                .replace("%d", words.toString())
                .replace("%g", if (isGeneral) GENERAL else "")
        ),
        ChatMessage(
            ChatRole.USER,
            "Request: ${request.text}\nWhat to write: $what\n\nNotes:\n" +
                sources.joinToString("\n\n") { (cited, text) -> "### $cited\n$text" }
        )
    )

    fun fromRequest(request: String, what: String): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.SYSTEM, FROM_REQUEST.replace("%d", FREE_WORDS.toString())),
        ChatMessage(ChatRole.USER, "Request: $request\nWhat to write: $what")
    )

    fun digest(request: String, name: String, text: String): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.SYSTEM, DIGEST),
        ChatMessage(ChatRole.USER, "Request: $request\n\n### $name\n$text")
    )
}
