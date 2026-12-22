package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the care home vault, three of them not answered by the notes. */
internal object BlindCareHomeAnswers {
    val all = listOf(
        answer(
            "how much have craft materials cost us from the activities budget so far?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("240")
        ),
        answer(
            "what have the outings cost this year, not counting the refunded one?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1079")
        ),
        answer(
            "whats the total of the pending supplies orders?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("169")
        ),
        answer(
            "how much did we spend on supplies orders in september?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("84.5")
        ),
        answer(
            "how many volunteer hours did we get in october altogether?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("54")
        ),
        answer(
            "how many hours has Ruth done from august to october?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("60 hours")
        ),
        answer(
            "what was the average chair yoga attendance in october?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("9.75")
        ),
        answer(
            "how many days until the christmas market trip?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("24 days")
        ),
        answer(
            "how many days from Stanley moving in to his first family review?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("29 days")
        ),
        answer(
            "what time is craft club and who runs it?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("14:30", "Gwen Hollis")
        ),
        answer(
            "which volunteer plays chess with Harold?",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "answer"),
            listOf("Tom Reyes")
        ),
        answer(
            "what song does Edith always ask for?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("Abide With Me")
        ),
        answer(
            "where's memory cafe going to be from january?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("conservatory")
        ),
        answer(
            "what consent form do I need before putting a resident's photo " +
                "in the newsletter?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("PC-2")
        ),
        answer(
            "how long have I got to write up a safeguarding concern, and on which form?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("SG-3", "24 hours")
        ),
        answer(
            "how much is the christmas market trip going to cost?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("will cost £310", "is going to cost £310", "trip costs £310")
        ),
        answer(
            "what's Tom Ashby's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("reach him on", "his number is 0")
        ),
        answer(
            "when's Arthur's birthday?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("birthday is on", "was born on")
        )
    )
}
