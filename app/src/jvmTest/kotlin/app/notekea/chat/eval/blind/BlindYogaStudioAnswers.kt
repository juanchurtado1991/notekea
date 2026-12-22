package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindYogaStudioAnswers {
    val all = listOf(
        answer(
            "what was the average turnout at saturday slow flow in october?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("20.8")
        ),
        answer(
            "how much did the studio spend on equipment in october after the strap refund?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1396"),
            lacks = listOf("1450")
        ),
        answer(
            "what did the studio spend in october, not counting rent, net of the refund?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("4086"),
            lacks = listOf("4181", "4140", "4235")
        ),
        answer(
            "how much have I got pending with suppliers?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1966")
        ),
        answer(
            "how much in retreat deposits am I actually holding right now?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1700"),
            lacks = listOf("1950")
        ),
        answer(
            "how many days till the retreat?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("121 days")
        ),
        answer(
            "what will the rent go up to at the next review?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("6855.84")
        ),
        answer(
            "who do I contact about the lease day to day?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Ingrid Vasquez")
        ),
        answer(
            "can I hire the studio out to other teachers on weekends without asking?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("6 days")
        ),
        answer(
            "how much did I pay the lodge as a deposit?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("2,400")
        ),
        answer(
            "who's covering Priya's sunday class this weekend?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("Jasper")
        ),
        answer(
            "what's Mia Okafor's cut of the inversions workshop money paid so far?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("182"),
            lacks = listOf("234")
        ),
        answer(
            "how much rent have I paid from august to november?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("26496")
        ),
        answer(
            "how many days between the floor polishing and the inversions workshop?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("9 days")
        ),
        answer(
            "which company is doing the minibus for the retreat?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Ridgeline Coaches")
        ),
        answer(
            "what did the plumber charge me?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("280")
        ),
        answer(
            "does Sophie have any dietary needs for the retreat?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("vegetarian", "gluten")
        ),
        answer(
            "what's the excess on my studio insurance?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        )
    )
}
