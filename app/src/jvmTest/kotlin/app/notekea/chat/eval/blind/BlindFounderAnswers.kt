package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFounderAnswers {
    val all = listOf(
        answer(
            "how much is marked Committed in the investor pipeline, not counting caliche?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("550")
        ),
        answer(
            "by how many dollars did MRR grow from june to october?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("10180")
        ),
        answer(
            "what was our average monthly MRR churn in Q3?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("1.5")
        ),
        answer(
            "what was gross burn in october if we leave out the one-off legal?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("123")
        ),
        answer(
            "how many days between the october board meeting and the term sheet deadline?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "date", "answer"),
            computed = listOf("36 days")
        ),
        answer(
            "how many days left until our target close for the seed?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("37 days")
        ),
        answer(
            "what does lonestar need from us before they'll renew?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("EDI")
        ),
        answer(
            "how big will the option pool be after the round?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("12%")
        ),
        answer(
            "how long is the no-shop in the caliche term sheet?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("45")
        ),
        answer(
            "what per-site price did we settle on at the august board meeting?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("1150")
        ),
        answer(
            "what's the salary band for the senior backend hire?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("165", "185")
        ),
        answer(
            "which customer pays us the most per month?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "read", "answer"),
            listOf("Hill Country Cold Chain")
        ),
        answer(
            "which customer invoices are overdue right now?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "date", "answer"),
            listOf("INV-1059")
        ),
        answer(
            "how much are customers still owing us in total?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "calculate", "answer"),
            computed = listOf("17900")
        ),
        answer(
            "when is the CSM supposed to start?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Q2 2027")
        ),
        answer(
            "what pre-money did mesquite propose?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        ),
        answer(
            "how many trucks does pecan street run?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        ),
        answer(
            "what salary did ben achebe ask for?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        )
    )
}
