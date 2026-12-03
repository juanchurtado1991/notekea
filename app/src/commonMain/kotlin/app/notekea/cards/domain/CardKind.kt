package app.notekea.cards.domain

/**
 * What a card asks, by the developer's rule of what is worth studying (2026-12-02). The model sorts each card (it reads
 * [told] and writes [id]); the code decides by [isStudied]. The kinds nobody studies come first: a small model takes
 * the first that fits, and knowledge fits anything (the E2B called 66 of 120 reviewed cards knowledge).
 */
enum class CardKind(
    val isStudied: Boolean,
    val told: String
) {
    NOTES_DATA(
        isStudied = false,
        told = "the notes' own data: a tag, when a note was made or changed, which note holds what or which to " +
            "look at, what a note is about, a state that passes (pending, paid, drafting)"
    ),
    CHANGING(
        isStudied = false,
        told = "what changes by the week: what is left in stock, whose turn it is in a rota"
    ),
    DAY_RECORD(
        isStudied = false,
        told = "a record of a day gone by: a task done, a receipt, a purchase, one sale, a session, a payment " +
            "made (one toward an event or a past trip's cost too), a row of a log or of a trip's diary"
    ),
    TRIVIAL(
        isStudied = false,
        told = "a trivial preference, a passing remark, a guess or an estimate (the price of something wished " +
            "for), a running total, an open question"
    ),
    LOOKUP(isStudied = false, told = "a phone number or a street address, looked up when needed"),
    RESTATED(isStudied = false, told = "the answer only says again what the question says"),
    KNOWLEDGE(
        isStudied = true,
        told = "a definition, a finding, a parameter or a rate, a rule, how something is done"
    ),
    TERMS(
        isStudied = true,
        told = "a figure or a term set or agreed, that stays: a rent, a price they sell at or what it costs " +
            "them to make, a term of a contract, a legal date, a warranty's end, a deadline, a savings target"
    ),
    HEALTH(isStudied = true, told = "a dose, an allergy, a diagnosis, a treatment"),
    LASTING_FACT(
        isStudied = true,
        told = "a fact that stays true of a person, a place or a thing: who has which role, a birthday, where " +
            "and when a business works; or the date, the nights or the budget of a trip or an event to come"
    );

    /** The word the model writes for it. */
    val id: String get() = name.lowercase()

    companion object {
        /** The kind the model wrote as [id]; null when it is none. */
        fun ofId(id: String): CardKind? = entries.firstOrNull { it.id == id }
    }
}
