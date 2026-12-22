package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindNurseAnswers {
    val all = listOf(
        answer(
            "how much overtime money is claimed but not paid yet?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("653.2")
        ),
        answer(
            "what's the total of my october actuals in the home budget, " +
                "leaving out savings?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1887")
        ),
        answer(
            "how much do I still owe on my bills?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("451.4")
        ),
        answer(
            "how many participatory CPD hours have I logged so far?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("17.5")
        ),
        answer(
            "how many days left until the union ballot closes?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("26 days")
        ),
        answer(
            "what time can I pick up the keys for the new house?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("13:00", "Parkgate Homes")
        ),
        answer(
            "how many days from today until completion on the house?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("30 days")
        ),
        answer(
            "is anyone lending me a van for the move?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("Aoife")
        ),
        answer(
            "which removal quote is cheapest once packing materials are added?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            listOf("Swiftvan")
        ),
        answer(
            "what's the average price of the three removal quotes, " +
                "not counting any packing extras?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("645")
        ),
        answer(
            "which of my certificates run out before the end of this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Fire safety", "ALS"),
            lacks = listOf("Manual handling")
        ),
        answer(
            "how many days before my ALS cert expires is the recert course?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("8 days")
        ),
        answer(
            "who's covering my long day on the 21st?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Chris Doyle"),
            lacks = listOf("Okafor")
        ),
        answer(
            "how many hours of nights am I rostered for in november?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("80.5")
        ),
        answer(
            "how many leave days have I got left, counting the december week " +
                "but not the february request?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("13 days")
        ),
        answer(
            "what did Tom want me to talk about at the branch meeting?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("staffing")
        ),
        answer(
            "how much did the survey on the new house cost?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            lacks = listOf("1180")
        ),
        answer(
            "what room is the delirium study day in?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("B12")
        ),
        answer(
            "when's the union branch meeting after tomorrow's one?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            lacks = listOf("2026-12-02", "2 december")
        )
    )
}
