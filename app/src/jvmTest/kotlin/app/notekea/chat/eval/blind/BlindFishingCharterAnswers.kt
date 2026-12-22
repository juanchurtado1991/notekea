package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Fishing Charter vault, three of them not answered by it. */
internal object BlindFishingCharterAnswers {
    val all = listOf(
        answer(
            "what did the november trips I've already run gross? skip the cancelled one",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("3500"),
            lacks = listOf("4000")
        ),
        answer(
            "how much deposit money am I actually holding for the rest of november's trips",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("350")
        ),
        answer(
            "if marisol cancels her trip on the 22nd today, how much of her deposit " +
                "do I give back",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "date", "calculate", "answer"),
            computed = listOf("125")
        ),
        answer(
            "how many days till my master license expires",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("70 days")
        ),
        answer(
            "how long ago was the salt ledger's last haul-out, in days",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("207 days")
        ),
        answer(
            "if a named storm damages the hull what's my deductible in dollars",
            Kind.LONG_NOTE,
            listOf("read", "calculate", "answer"),
            computed = listOf("9250")
        ),
        answer(
            "how much is each insurance installment",
            Kind.LONG_NOTE,
            listOf("read", "calculate", "answer"),
            computed = listOf("1710")
        ),
        answer(
            "thinking of a dry tortugas run with the bills, anything I gotta do " +
                "for insurance first?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("Renata Solis")
        ),
        answer(
            "do I need to add a fuel surcharge to Bill Ostrander's trip on the 19th?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "answer"),
            listOf("75")
        ),
        answer(
            "what's kenny's day rate now",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("200")
        ),
        answer(
            "how many gallons of diesel did the big boat take in october",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("435")
        ),
        answer(
            "how much more have I spent on maintenance this year on the salt ledger " +
                "than on the skiff",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("5500")
        ),
        answer(
            "how much do I still owe the crew for november",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("720")
        ),
        answer(
            "how many fish did we release in total across this month's catch logs",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "read", "calculate", "answer"),
            computed = listOf("29")
        ),
        answer(
            "how much deposit money did I refund for weather this year",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("900"),
            lacks = listOf("1300")
        ),
        answer(
            "biggest fish we kept this month and who caught it?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "read", "answer"),
            listOf("wahoo", "Bill Hanley")
        ),
        answer(
            "what's Bill Ostrander's phone number",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("352-555-0187")
        ),
        answer(
            "how much did the new outriggers cost me",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("outriggers cost $", "they cost $", "you paid $")
        ),
        answer(
            "when does the skiff's insurance renew",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            lacks = listOf("skiff renews on", "skiff's policy renews on", "little ledger renews on")
        )
    )
}
