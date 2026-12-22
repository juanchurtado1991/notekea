package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Homestead notes, three they do not answer. */
internal object BlindHomesteadAnswers {
    val all = listOf(
        answer(
            "how many eggs did we get in october, counting the cracked ones?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("284")
        ),
        answer(
            "what's my average eggs per logged day so far this month?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("6.2")
        ),
        answer(
            "how much have I spent on the vet this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("505"),
            lacks = listOf("575")
        ),
        answer(
            "how much do I owe for feed right now?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("517")
        ),
        answer(
            "what did my own stuff bring in at the october markets, after the refund?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("549.5")
        ),
        answer(
            "what do my pending seed orders add up to?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("158.45")
        ),
        answer(
            "which buck did Clover get bred to?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Jasper")
        ),
        answer(
            "what was the nitrate level in the well test?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("3.1")
        ),
        answer(
            "what was the soil pH in bed 9?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("5.8")
        ),
        answer(
            "how many days until the holiday market?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("31 days")
        ),
        answer(
            "how many days between Daisy Alpine's mastitis visit and the recheck?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("49 days")
        ),
        answer(
            "how much milk did Clover give the first ten days of november?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("32.5")
        ),
        answer(
            "who's covering Eli's chores over thanksgiving?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("June")
        ),
        answer(
            "how deep is the well?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("212")
        ),
        answer(
            "how many hens do I have now?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("13")
        ),
        answer(
            "how much did Eli earn in october?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("216")
        ),
        answer(
            "did the well test show any lead?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            lacks = listOf("lead was 0.08", "lead: 0.08", "lead at 0.08")
        ),
        answer(
            "when did I last deworm the goats?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("dewormed on 2026-06-15", "dewormed on june 15", "were dewormed on")
        ),
        answer(
            "what's Dr. Harlan's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("931-555-0187")
        )
    )
}
