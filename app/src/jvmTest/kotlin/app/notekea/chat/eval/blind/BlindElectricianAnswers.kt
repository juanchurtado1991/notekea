package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Electrician vault, three of them not answered by the notes. */
internal object BlindElectricianAnswers {
    val all = listOf(
        answer(
            "what's the gate code at Kelly Nguyen's?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("4471")
        ),
        answer(
            "what did the Nguyen kitchen materials cost, not counting the returned dimmer?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1136")
        ),
        answer(
            "how much is still to come on the Nguyen kitchen after the deposit?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("2436")
        ),
        answer(
            "how much am I owed in unpaid invoices?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("4830")
        ),
        answer(
            "who owes me the most right now?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Morrison Strata"),
            lacks = listOf("greg holt owes the most")
        ),
        answer(
            "who's taking the asbestos board out at the Fraser job?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("ClearAir")
        ),
        answer(
            "who's got the meter box key at Fraser's?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Barry")
        ),
        answer(
            "what colour are the RCD test stickers I put on the boards?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("orange")
        ),
        answer(
            "how many days till my public liability renews?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("59 days")
        ),
        answer(
            "what have I actually spent on tools this year, refunds taken off?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1108")
        ),
        answer(
            "what's the van cost me out of pocket this year, fuel aside?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2206")
        ),
        answer(
            "how many km left before the van's next service?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "search", "read", "calculate", "answer"),
            computed = listOf("6580")
        ),
        answer(
            "what did Tayla earn on site the week of 2 Nov?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("871")
        ),
        answer(
            "what's my average fill-up cost in the fuel log?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("109")
        ),
        answer(
            "how many days till Tayla's next TAFE block starts?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "date", "answer"),
            computed = listOf("89 days")
        ),
        answer(
            "who's the strata manager on the stairwell job?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Denise Kowalski")
        ),
        answer(
            "what's Greg Holt's email?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("@")
        ),
        answer(
            "how much is my public liability premium?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("premium is $", "premium was $", "premium is 20")
        ),
        answer(
            "what's the gate code at Kelly Fraser's?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            lacks = listOf("fraser's gate code is 4471", "fraser's code is 4471")
        )
    )
}
