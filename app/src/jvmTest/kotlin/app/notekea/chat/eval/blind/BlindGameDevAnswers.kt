package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindGameDevAnswers {
    val all = listOf(
        answer(
            "how much did mossback make in Q1 across all the stores?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("6730"),
            lacks = listOf("7030")
        ),
        answer(
            "which month was mossback's best, all stores together?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            listOf("March"),
            listOf("3170")
        ),
        answer(
            "how many hours has sam okafor billed me so far",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("87")
        ),
        answer(
            "what do all my hardware orders add up to, leaving out the refunded one?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1298.47"),
            lacks = listOf("1947.47")
        ),
        answer(
            "how many days until the bank meeting?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("21 days")
        ),
        answer(
            "how long did the fishing softlock take to fix?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("16 days")
        ),
        answer(
            "how many days left before the festival deadline?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("23 days")
        ),
        answer(
            "did i pay the festival fee yet?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("60")
        ),
        answer(
            "how do i pay sam delisle?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("e-transfer")
        ),
        answer(
            "which tester found the save bug?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Ravi")
        ),
        answer(
            "how much hp does the drowned keeper have?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("1800")
        ),
        answer(
            "what's tidewell's internal resolution again",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("384", "216")
        ),
        answer(
            "is photo mode going in the launch build?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("update")
        ),
        answer(
            "what's the average fun score across my playtests?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("3.8")
        ),
        answer(
            "which critical bugs are still open?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("B-03", "B-09"),
            lacks = listOf("B-06")
        ),
        answer(
            "how many copies of mossback did i sell on the eshop in may?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("405 copies")
        ),
        answer(
            "what's priya's hourly rate?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("38")
        ),
        answer(
            "what did brightkite offer me for the deal?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("70/30")
        )
    )
}
