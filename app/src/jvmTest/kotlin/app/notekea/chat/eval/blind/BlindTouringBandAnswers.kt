package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTouringBandAnswers {
    val all = listOf(
        answer(
            "how much have the venues actually paid us so far?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3650"),
            lacks = listOf("4000")
        ),
        answer(
            "how much do venues still owe us for shows we've already played?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1350")
        ),
        answer(
            "what did merch actually bring in on leg one after refunds?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3900"),
            lacks = listOf("3970")
        ),
        answer(
            "how much have I spent on fuel itself? not parking or tolls",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("411"),
            lacks = listOf("460")
        ),
        answer(
            "how many days till we start recording at greywater?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("33 days")
        ),
        answer(
            "how many days between the saltmarsh reply deadline and the festival itself?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("207 days")
        ),
        answer(
            "what's ollie sato's day rate?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("240")
        ),
        answer(
            "what commission does the agency take on our shows?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("12%")
        ),
        answer(
            "how much notice do we have to give to get out of the harbourline deal?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("90 days")
        ),
        answer(
            "which songs is mags playing on at greywater?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Lowtide Hymn", "Saltlight"),
            lacks = listOf("Paper Saints")
        ),
        answer(
            "what's the capacity of the cardiff venue?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("520")
        ),
        answer(
            "how many songs are in the headline set, encore included?",
            Kind.DOCUMENT,
            listOf("search", "read", "count", "answer"),
            computed = listOf("15 songs")
        ),
        answer(
            "who's drumming in cardiff?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Ollie Sato")
        ),
        answer(
            "what's our average guarantee across all eight shows?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("975")
        ),
        answer(
            "how many tees did we sell on leg one, not counting the refunded one?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("106")
        ),
        answer(
            "how much is saltmarsh paying us?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("1200")
        ),
        answer(
            "what's mags ferreira's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("07700")
        ),
        answer(
            "what time is load-in at the hollow arch?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            lacks = listOf("15:30", "16:00", "16:30")
        )
    )
}
