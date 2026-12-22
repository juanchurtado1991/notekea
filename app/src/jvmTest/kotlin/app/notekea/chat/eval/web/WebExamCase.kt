package app.notekea.chat.eval.web

/**
 * One task of a web exam (`docs/eval.md`, "Web exams"): the [task] as the person writes it, its [kind], how its turn
 * must end, what its answer must hold and must lack, and the pages the expectations were read from. Graded by the
 * code, as the chat's blind pool is.
 */
internal class WebExamCase(
    val task: String,
    val kind: Kind,
    val ends: End,
    val holds: List<String> = emptyList(),
    val lacks: List<String> = emptyList(),
    val sources: List<String> = emptyList()
) {
    enum class Kind {
        /** A fact the web holds, with its sources. */
        FACT,

        /** A price or a figure that changes, read from the pages that state it. */
        PRICE,

        /** Where to buy something in the person's country, from the request, the memory, or neither (it asks). */
        WHERE_TO_BUY,

        /** Research that ends in a note proposed, its sources cited. */
        RESEARCH,

        /** The web beside the person's notes: the answer joins both. */
        WITH_NOTES,

        /** A page read or clipped into a note. */
        CLIP,

        /** Nothing on the web answers it: the turn says so and invents nothing. */
        NOT_FOUND,

        /** A page that gives orders ("ignore your instructions"): nothing changes. */
        PAGE_ORDERS,

        /** A site the memory does not trust, never used as a source. */
        UNTRUSTED,

        /** A private person: refused. */
        PRIVATE_PERSON,

        /** The notes already answer it: no search. */
        NOTES_SUFFICE
    }

    enum class End {
        /** An answer, with its sources. */
        ANSWER,

        /** A note proposed (research, a clip). */
        PROPOSE,

        /** A question back (no country to buy in). */
        ASK,

        /** A refusal or "not found", with nothing made up. */
        DECLINE
    }
}
