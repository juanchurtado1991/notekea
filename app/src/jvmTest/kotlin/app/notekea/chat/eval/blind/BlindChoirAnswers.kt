package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Choir vault, three of them not answered by the notes. */
internal object BlindChoirAnswers {
    val all = listOf(
        answer(
            "how much have we collected in subs this term, after the refund?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("690")
        ),
        answer(
            "how much subs is still owed?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("165")
        ),
        answer(
            "what's our average attendance this term so far?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("19.75")
        ),
        answer(
            "how much ticket money have we taken for the winter concert?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1140")
        ),
        answer(
            "what are the total costs in the winter concert budget?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("685")
        ),
        answer(
            "what do the pending sheet music orders come to?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("168")
        ),
        answer(
            "what have we actually spent on sheet music that's arrived, after the refund?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("234.5")
        ),
        answer(
            "how many days till the winter concert?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("31 days")
        ),
        answer(
            "how many days has Rhian Hughes been off on leave now?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("42 days")
        ),
        answer(
            "who's playing piano at rehearsal on the 25th?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Lisa Moffat")
        ),
        answer(
            "what's the dress code for the winter concert?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("red scarves")
        ),
        answer(
            "how much notice do we have to give for the AGM?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("21")
        ),
        answer(
            "how many days till the AGM?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("77 days")
        ),
        answer(
            "how long is the winter concert programme, not counting the interval?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("35 min")
        ),
        answer(
            "which venue has the biggest deposit we still haven't paid?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Penylan")
        ),
        answer(
            "what's Dafydd Price's email?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("dafydd.price@")
        ),
        answer(
            "how many tickets did we sell for last year's winter concert?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("last year we sold", "last year you sold")
        ),
        answer(
            "what time does the winter concert finish?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("finishes at", "ends at")
        )
    )
}
