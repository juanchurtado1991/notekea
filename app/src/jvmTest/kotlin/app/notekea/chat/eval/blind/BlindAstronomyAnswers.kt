package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindAstronomyAnswers {
    val all = listOf(
        answer(
            "how much in dues have we actually collected this year?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("295")
        ),
        answer(
            "who still hasn't paid their dues?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Marisol Vega", "Carla Benitez", "Felix Moreno")
        ),
        answer(
            "how much has the club paid out this year, not counting what the grant covered?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("1218")
        ),
        answer(
            "what did the meeting room cost us in total this year?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("480")
        ),
        answer(
            "which line of the club budget are we over on so far?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            listOf("Insurance")
        ),
        answer(
            "how much of my own gear budget have I spent so far?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("216")
        ),
        answer(
            "how many days since I last observed at Ortiz Ranch?",
            Kind.SEVERAL_NOTES,
            listOf("list", "date", "answer"),
            computed = listOf("18 days")
        ),
        answer(
            "how many days until the club insurance renews?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "date", "answer"),
            computed = listOf("96 days")
        ),
        answer(
            "what's the gate combo at the ranch now?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("4471"),
            lacks = listOf("combo is 3316", "combination is 3316")
        ),
        answer(
            "what's the part number for the altitude bearing pads on my dob?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("CD-PTFE-22")
        ),
        answer(
            "how long should I let my scope cool down before observing?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("45")
        ),
        answer(
            "which objects did I miss in the messier marathon?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("M74", "M30")
        ),
        answer(
            "what's my average seeing across my observing logs since september?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "read", "read", "calculate", "answer"),
            computed = listOf("3.6")
        ),
        answer(
            "how many public visitors did the two fall star parties get altogether?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("127")
        ),
        answer(
            "how many days after buying the dob did I get first light?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("14 days")
        ),
        answer(
            "what's the focal length of Dave Lindqvist's refractor?",
            Kind.DOCUMENT,
            listOf("read", "answer")
        ),
        answer(
            "what was the SQM reading at the october star party?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "answer"),
            lacks = listOf("star party was 21.8", "star party was 19.4", "star party was 21.6")
        ),
        answer(
            "what's Priya's phone number?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("is 520-555")
        )
    )
}
