package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHouseholdAnswers {
    val all = listOf(
        answer(
            "how much have we spent so far this month in the household budget?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1346.05")
        ),
        answer(
            "what's the total of the bills we still haven't paid this month?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("587.27")
        ),
        answer(
            "how much do our subscriptions cost a month now?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("94.97"),
            lacks = listOf("106.97")
        ),
        answer(
            "how many days until the mortgage renews?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("110 days")
        ),
        answer(
            "how much did we actually make at the garage sale?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("216"),
            lacks = listOf("406", "266")
        ),
        answer(
            "how much is left in the kitchen reno budget after what we've already paid?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("34938")
        ),
        answer(
            "how many days between the reno start and the scheduled finish?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("53")
        ),
        answer(
            "total of our receipted donations so far this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("545"),
            lacks = listOf("585")
        ),
        answer(
            "how much more is the contractor we picked than the cheapest quote?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("Brennan"),
            listOf("1700")
        ),
        answer(
            "how long is the warranty on the reno work?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Okafor", "2 year")
        ),
        answer(
            "what interest is the emergency fund earning?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("3.1")
        ),
        answer(
            "if we're at theo's parents over christmas is a frozen pipe still covered " +
                "by the home insurance?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("daily")
        ),
        answer(
            "do we have to tell the insurance company about the kitchen reno?",
            Kind.LONG_NOTE,
            listOf("search", "read", "read", "answer"),
            listOf("30 days")
        ),
        answer(
            "is the car loan rate higher than the mortgage rate? by how much?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("6.29", "4.39"),
            listOf("1.9")
        ),
        answer(
            "how much more do we need to save for lisbon?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2320")
        ),
        answer(
            "what's our house assessed at for property tax?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("780,000", "815,000")
        ),
        answer(
            "how much was biscuit's vet bill this month?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("92.30")
        ),
        answer(
            "what's the policy number on the life insurance?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("HX-448120", "CA-77310")
        )
    )
}
