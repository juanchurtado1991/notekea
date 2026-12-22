package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered (or honestly not answered) from the Blind Housing Coop vault. */
internal object BlindHousingCoopAnswers {
    val all = listOf(
        answer(
            "how much do we still owe contractors in open invoices?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("5080"),
            lacks = listOf("6010")
        ),
        answer(
            "total fee arrears still open, leaving out the Okafors since they're on a plan?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("848"),
            lacks = listOf("1444")
        ),
        answer(
            "how many days until the next assembly?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("22 days")
        ),
        answer(
            "how many days has Anna Novak lived here now?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("528 days")
        ),
        answer(
            "how much is the renovation fund short of the renovation budget total?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("48885")
        ),
        answer(
            "who's the technician that looks after our boiler?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("Brandstätter")
        ),
        answer(
            "per the bylaws who deals with a dispute between members first?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("arbitration committee")
        ),
        answer(
            "how long can a member sublet their flat under the bylaws?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("24 months")
        ),
        answer(
            "who did we elect as auditor in September?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Stastny")
        ),
        answer(
            "what's the average monthly fee across all ten units?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("492.7")
        ),
        answer(
            "total floor area of all the units in m²?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("645")
        ),
        answer(
            "which unit pays the highest monthly fee and how much?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("3A", "649")
        ),
        answer(
            "how many days late were the Sorgers with their October fee?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "date", "answer"),
            computed = listOf("34 days")
        ),
        answer(
            "what will the elevator safety inspection cost us?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("inspection costs 685", "inspection will cost 685")
        ),
        answer(
            "what's Anna Berger's phone number?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf(
                "her number is 0664",
                "berger's number is 0664",
                "berger's phone is 0664"
            )
        ),
        answer(
            "by how much are the fees going up in 2027?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("increase of 3", "goes up by 3", "rise of 3", "increase is 0.90")
        ),
        answer(
            "what colour did we pick for the new facade?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("light ivory")
        ),
        answer(
            "who's making the new courtyard benches?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Holzwerk Mayr")
        )
    )
}
