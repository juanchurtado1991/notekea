package app.notekea.cards.domain

/**
 * What a card asks. Knowledge, what was set or agreed, health and what stays true of someone or something are worth
 * studying; the rest is not. The model sorts each card (reads [told], writes [id]); the code decides by [isStudied].
 */
enum class CardKind(
    val isStudied: Boolean,
    val told: String
) {
    KNOWLEDGE(
        true,
        "something to know and use again: a definition, a finding, a parameter or a rate, a rule, how " +
            "something is done"
    ),
    TERMS(
        true,
        "a figure or a term set or agreed, that stays: a rent, a price they sell at or what it costs " +
            "them to make, a term of a contract, a legal date, a warranty's end, a deadline, a savings target"
    ),
    HEALTH(true, "a dose, an allergy, a diagnosis, a treatment"),
    LASTING_FACT(
        true,
        "a fact that stays true of a person, a place or a thing: who has which role, a birthday, where " +
            "and when a business works; or the date, the nights or the budget of a trip or an event to come"
    ),
    NOTES_DATA(
        false,
        "the notes' own data: a tag, when a note was made or changed, which note holds what, what a " +
            "note is about, a state that passes (pending, paid, drafting)"
    ),
    CHANGING(
        false,
        "what changes by the week: what is left in stock, whose turn it is in a rota"
    ),
    DAY_RECORD(
        false,
        "a record of a day gone by: a task done, a receipt, a purchase, one sale, a session, a payment " +
            "made, a row of a log or of a trip's diary"
    ),
    TRIVIAL(
        false,
        "a trivial preference, a passing remark, a guess, a running total, an open question"
    ),
    LOOKUP(
        false,
        "what one only looks up when needed: a phone number, an address"
    ),
    YES_OR_NO(
        false,
        "only whether something is so or not: the whole answer is a yes or a no, in any language"
    ),
    RESTATED(false, "the answer only says again what the question says");

    /** The word the model writes for it. */
    val id: String get() = name.lowercase()

    companion object {
        /** The kind the model wrote as [id]; null when it is none. */
        fun ofId(id: String): CardKind? = entries.firstOrNull { it.id == id }
    }
}
