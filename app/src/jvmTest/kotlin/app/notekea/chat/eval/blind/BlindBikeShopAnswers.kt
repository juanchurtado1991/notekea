package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Bike Shop vault, three of them not answered by the notes. */
internal object BlindBikeShopAnswers {
    val all = listOf(
        answer(
            "how much did Femke end up paying for her service after the bar tape refund?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("190")
        ),
        answer(
            "how many days until the christmas ride?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("39 days")
        ),
        answer(
            "how many days was Noor's wheel in the shop before it was ready?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("22 days")
        ),
        answer(
            "how much is still unpaid across all my invoices?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("411.50")
        ),
        answer(
            "how many people are in the ride group?",
            Kind.DOCUMENT,
            listOf("search", "read", "count", "answer"),
            computed = listOf("19")
        ),
        answer(
            "whats the average number of riders on the autumn rides so far?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("13.5")
        ),
        answer(
            "how long are e-bike batteries under warranty?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("18 months")
        ),
        answer(
            "how long does a customer have to report a defect?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("30 days")
        ),
        answer(
            "what day do the old tyres get picked up?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Thursday")
        ),
        answer(
            "what time do we start the gooi ride?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("9:00")
        ),
        answer(
            "how many km longer is the gooi ride than the christmas ride?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("46")
        ),
        answer(
            "who's supplying the pads for Lars de Wit's cargo bike?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Remwerk")
        ),
        answer(
            "what do my monthly costs come to without the loan repayment?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1864")
        ),
        answer(
            "how much rental money do I get from the november bookings, not counting " +
                "the cancelled ones?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("460")
        ),
        answer(
            "which repair tickets are still open?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            listOf("T-1038", "T-1052", "T-1053")
        ),
        answer(
            "what's Lars de Wit's email?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("email is lars")
        ),
        answer(
            "how much is the deposit for a tandem?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("tandem deposit is €", "for a tandem is €")
        ),
        answer(
            "what time does the christmas ride start?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("christmas ride starts at 0", "christmas ride starts at 1")
        )
    )
}
