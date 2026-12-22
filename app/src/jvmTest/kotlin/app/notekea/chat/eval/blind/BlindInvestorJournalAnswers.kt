package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Investor Journal vault, three of them not answered by it. */
internal object BlindInvestorJournalAnswers {
    val all = listOf(
        answer(
            "how much actually went into Tallow in October?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1600")
        ),
        answer(
            "what's my average a month into Tallow from July to October, " +
                "only what went through",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "calculate", "answer"),
            computed = listOf("1225")
        ),
        answer(
            "in the FY2026 distributions how much came as cash rather than reinvested?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1011")
        ),
        answer(
            "how many days until Ruth's binding nomination lapses?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("39 days")
        ),
        answer(
            "how many days is Ruth's term deposit from opening to maturity?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("276 days")
        ),
        answer(
            "how much bigger is my super than Ruth's, " +
                "going by the balances on the two Super notes?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("31420")
        ),
        answer(
            "how much have I paid Tallow in fees since July, " +
                "not counting anything refunded?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("88")
        ),
        answer(
            "what's Tallow's FX conversion fee?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("0.6")
        ),
        answer(
            "who's the custodian for the Northgate fund?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Harbourline")
        ),
        answer(
            "what's the buy/sell spread on NGI if I invested direct?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("0.08")
        ),
        answer(
            "how much was my FY2026 tax refund in the end?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("1184.6"),
            lacks = listOf("refund was about $900")
        ),
        answer(
            "how many BDX units did I buy in the Sep 2026 rebalance?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("43 units")
        ),
        answer(
            "how far is my savings from the emergency fund target?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("8350")
        ),
        answer(
            "what does the insurance in my super cost a week?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("11.40")
        ),
        answer(
            "what did the Sep 2026 quarter distributions come to all up?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("217")
        ),
        answer(
            "what's Ruth's super member number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf(
                "ruth's member number is ks-448120",
                "her member number is ks-448120"
            )
        ),
        answer(
            "what's Martin Osei's email?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("osei's email is martin@", "his email is martin@")
        ),
        answer(
            "what rate will Ruth's term deposit roll over at?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("the rollover rate is 4.40", "will roll over at 4.40")
        )
    )
}
