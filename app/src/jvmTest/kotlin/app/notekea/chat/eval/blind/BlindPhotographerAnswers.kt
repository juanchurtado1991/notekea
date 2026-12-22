package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindPhotographerAnswers {
    val all = listOf(
        answer(
            "what's the total of my unpaid invoices?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("5035")
        ),
        answer(
            "how much did the paid invoices actually bring in, after the Calder refund?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("2150"),
            lacks = listOf("2285")
        ),
        answer(
            "what did the business spend in october? skip the personal stuff",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("580"),
            lacks = listOf("672", "644", "608")
        ),
        answer(
            "how much am I paying marcus for the pike gala and the ellis wedding together?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("495")
        ),
        answer(
            "how many days do I have left to deliver the hollis gallery?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("32 days")
        ),
        answer(
            "per my contract how long do galleries stay online, " +
                "and what's the reactivation fee?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("18 months", "75")
        ),
        answer(
            "how much did I pay for the 85mm?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("2299")
        ),
        answer(
            "where do vendors park for the ellis wedding?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "answer"),
            listOf("lot C")
        ),
        answer(
            "which galleries still haven't been delivered?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Westbrook", "Sandoval", "Hollis"),
            lacks = listOf("Lowe")
        ),
        answer(
            "of the upcoming bookings with the deposit paid, " +
                "which one has the biggest balance left?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Ellis", "2730")
        ),
        answer(
            "how many days till teresa's wedding?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("157 days")
        ),
        answer(
            "what did I pay in total for the gear I still own?",
            Kind.LONG_NOTE,
            listOf("read", "calculate", "answer"),
            computed = listOf("16991"),
            lacks = listOf("18089")
        ),
        answer(
            "is my editing laptop covered by the gear insurance?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("renter")
        ),
        answer(
            "what photo did the ellis mom ask for on our call?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("quilt")
        ),
        answer(
            "how many days until jordan ellis's balance is due?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("10 days")
        ),
        answer(
            "what's marcus's instagram?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("@lenalights")
        ),
        answer(
            "what did I charge for the lowe baby shower?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("1800")
        ),
        answer(
            "what time does teresa's wedding start?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("13:00")
        )
    )
}
