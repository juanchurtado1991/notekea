package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindApplicantAnswers {
    val all = listOf(
        answer(
            "how much have i paid in app fees so far",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("195")
        ),
        answer(
            "how much do I still owe in application fees?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("185")
        ),
        answer(
            "what's my SAT superscore?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("1440")
        ),
        answer(
            "what's my average AP score",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("4.2")
        ),
        answer(
            "what would sound valley actually cost me per year after grants and " +
                "scholarships, not counting loans or work-study?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("30900")
        ),
        answer(
            "which school has the lowest estimated net price?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Rainier State")
        ),
        answer(
            "how many days between when I submitted the FAFSA and when the Sound Valley " +
                "offer came?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("34 days")
        ),
        answer(
            "how many days left until the washington futures deadline?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("81 days")
        ),
        answer(
            "what's the word limit for the rainier state honors essay?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("350")
        ),
        answer(
            "what did mr ortiz want from me for his rec letter?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("brag sheet", "build log")
        ),
        answer(
            "how many words is the latest draft of my personal statement?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("641")
        ),
        answer(
            "what's our SAI?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("8,200")
        ),
        answer(
            "who's interviewing me for northbridge?",
            Kind.LONG_NOTE,
            listOf("search", "read", "read", "answer"),
            listOf("Colin Marsh")
        ),
        answer(
            "how much have the campus visits actually cost so far, not counting refunds?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("313")
        ),
        answer(
            "which tour did I rate higher, cascade pacific or rainier state?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Cascade Pacific")
        ),
        answer(
            "how much is the greenlake award worth?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("2,500")
        ),
        answer(
            "what was my PSAT score?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("your psat score was")
        ),
        answer(
            "when does cascade pacific release ED decisions?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        ),
        answer(
            "what's hannah lee's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("her number is 206-555-0143")
        )
    )
}
