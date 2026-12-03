package app.notekea.cards.domain

/** What became of a card the model proposed (4.6): kept, or the first check it failed. */
enum class CardVerdict {
    /** Its question or its answer is empty. */
    BLANK,

    /** The note already has it as a card. */
    KNOWN,

    /** Its answer says only what its question writes: an open question copied, a link's name asked and given. */
    ECHO,

    /** Its question, its note's name before it, does not write its subject: "What is his rent?" of Laura's flat. */
    UNNAMED,

    /** Its answer writes a word neither its sentence nor its subject holds: "paved" of "Cherry Creek path". */
    UNSOURCED,

    /** Its answer writes a figure its sentence does not hold: "610 USD" from a sentence that writes 320. */
    UNFIGURED,

    /** Its answer drops a limit its sentence writes: "300 USD" from "hasta 300 USD cada año". */
    UNLIMITED,

    /** The reranker finds that its sentence does not back the question and its answer. */
    UNBACKED,

    /** A card kept before it asks the same, or more than a note's cards were made. */
    REPEATED,

    /** The model sorts what it asks among what nobody studies: a rota's turn, a day's record ([CardKind]). */
    UNSTUDIED,

    KEPT
}
