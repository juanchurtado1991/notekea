package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHistoryThesisAnswers {
    val all = listOf(
        answer(
            "what's the call number for the kirkcaldy flax letters?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("RH15/88/3")
        ),
        answer(
            "how many words have I got across all my chapters so far?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "calculate", "answer"),
            computed = listOf("41360")
        ),
        answer(
            "how many days until the Utrecht conference?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("64 days")
        ),
        answer(
            "what did my supervisors say chapter 2 has to be cut to?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("16,000")
        ),
        answer(
            "in Merchants of the Northern Sea, what year did Ramsay & Ord go bankrupt?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("1847")
        ),
        answer(
            "which ship had the biggest timber cargo in my Leith ledger transcriptions?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Janet")
        ),
        answer(
            "who's chairing my annual review panel this year?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Euan Fraser")
        ),
        answer(
            "how much am I still waiting to get back from my expense claims?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("365"),
            lacks = listOf("383")
        ),
        answer(
            "average words per session in my writing log for november?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("772")
        ),
        answer(
            "how many words over its thesis plan target is chapter 2 right now?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("4450")
        ),
        answer(
            "which of the books I've taken notes on did I rate highest?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("Ports and Paperwork")
        ),
        answer(
            "how many days did Helen have my chapter 3 draft before she sent comments back?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("38 days")
        ),
        answer(
            "what time's my thursday tutorial?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("15:10")
        ),
        answer(
            "how much travel funding have I actually been awarded in total?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("825")
        ),
        answer(
            "who wrote the main secondary source for chapter 4?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("Ellwood")
        ),
        answer(
            "which of my students has an extension on the first essay?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("Callum Reid")
        ),
        answer(
            "what's Helen Grant's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf(
                "her number is 0131",
                "helen's number is 0131",
                "her phone number is 0131"
            )
        ),
        answer(
            "what's the ISBN of The Flax Frontier?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("isbn is 978")
        ),
        answer(
            "how much is my hotel in Utrecht costing?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf(
                "utrecht hotel costs £336",
                "utrecht hotel was £336",
                "hotel in utrecht costs £"
            )
        )
    )
}
