package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Interior Design vault. */
internal object BlindInteriorDesignAnswers {
    val all = listOf(
        answer(
            "how much have I spent on hampstead so far, not counting my fee?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("24970")
        ),
        answer(
            "total of whats still pending on the hampstead orders?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("6316")
        ),
        answer(
            "which line is over budget on the islington flat and by how much",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            listOf("Contractors"),
            listOf("470")
        ),
        answer(
            "how much am I owed in unpaid invoices right now",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3905")
        ),
        answer(
            "what did the business spend in october, leaving out the " +
                "refunded one and the personal one?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("981")
        ),
        answer(
            "how many days till the hampstead sofa arrives?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("22 days")
        ),
        answer(
            "whats the weekly storage charge in my T&Cs?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("£45")
        ),
        answer(
            "if a client disputes a bill and we can't sort it ourselves, " +
                "what comes before court?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("mediation")
        ),
        answer(
            "is ravi allergic to anything I should know about?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("feather")
        ),
        answer(
            "what finish are the hampstead alcove shelves getting?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Smoked Sage")
        ),
        answer(
            "how many days later than first promised is meera's fern fabric " +
                "now due?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("7 days")
        ),
        answer(
            "which supplier gives me the best trade discount?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "answer"),
            listOf("Fenwick", "20%")
        ),
        answer(
            "whats the total value of pending orders across all three projects?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("10650")
        ),
        answer(
            "average day rate of my contractors?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("277.5")
        ),
        answer(
            "who's my next client meeting with and when?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Meera", "15:30")
        ),
        answer(
            "whats tom ashby's email",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("tom@", "tom.ashby@", "ashby@")
        ),
        answer(
            "what do I charge for weekend work?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("arrangement"),
            lacks = listOf("weekend rate is £", "weekends are £")
        ),
        answer(
            "what budget did hannah lowe give for her kitchen?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("her budget is £40", "budget of £40", "budget is around £40")
        )
    )
}
