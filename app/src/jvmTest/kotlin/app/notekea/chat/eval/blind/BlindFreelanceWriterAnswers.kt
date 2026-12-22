package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFreelanceWriterAnswers {
    val all = listOf(
        answer(
            "how much am I owed in overdue invoices?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("1380"),
            lacks = listOf("2520")
        ),
        answer(
            "what's my deductible expenses total so far?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("764"),
            lacks = listOf("898", "853", "809")
        ),
        answer(
            "how many days are there between the canal swimmers deadline and the" +
                " Greenmoor deadline?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("56")
        ),
        answer(
            "if it's still unpaid on 30 November, how many days overdue will the Portrane" +
                " invoice be?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("57")
        ),
        answer(
            "which outlet have I published the most words with this year, and how many?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            listOf("Northlight"),
            listOf("5800")
        ),
        answer(
            "add up how many days each of my pending pitches has been waiting since I sent" +
                " it: what's the total?",
            Kind.DOCUMENT,
            listOf("read", "date", "calculate", "answer"),
            computed = listOf("44")
        ),
        answer(
            "what PO number goes on the rent pressure zones invoice?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("PO-LED-2207"),
            lacks = listOf("PO-LED-2140")
        ),
        answer(
            "who do I chase about the Portrane invoice?",
            Kind.SEVERAL_NOTES,
            listOf("read", "search", "read", "answer"),
            listOf("Brid Kehoe")
        ),
        answer(
            "what ammonia reading did Aoife get beside the farm?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("38 mg")
        ),
        answer(
            "how much was Declan Moran paid for each night load?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("€40"),
            lacks = listOf("€25")
        ),
        answer(
            "what's my working estimate of how much extra waste went in at Portrane?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("3,400")
        ),
        answer(
            "how long is the full Rented Lives manuscript meant to be?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("85,000"),
            lacks = listOf("12,000")
        ),
        answer(
            "which of my editors pays the best per word, and which pays the worst?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "answer"),
            listOf("Siobhan Kerr", "Ravi Menon")
        ),
        answer(
            "what will my current commissions pay altogether?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("7700")
        ),
        answer(
            "what's the average amount of my paid invoices?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("1115")
        ),
        answer(
            "what's Siobhan's phone number?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("086 550 2914", "01 677 3021", "087 214 6630")
        ),
        answer(
            "what time is Maeve calling me?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            lacks = listOf("14:30", "10:00", "09:30")
        ),
        answer(
            "what did Atlantic Current pay me for the Kildare rents piece?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            lacks = listOf("285")
        )
    )
}
