package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTechLeadAnswers {
    val all = listOf(
        answer(
            "how much have we actually paid for conferences this year?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("3940"),
            lacks = listOf("4890", "5530")
        ),
        answer(
            "how much of the team budget is left if I only count what's been paid?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("15020"),
            lacks = listOf("10220")
        ),
        answer(
            "how many points did we complete in total over the last 3 finished sprints?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("93"),
            lacks = listOf("84")
        ),
        answer(
            "how many days till payouts v2 goes GA?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("96")
        ),
        answer(
            "how many days from today to the ledger cutover?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("76"),
            lacks = listOf("62")
        ),
        answer(
            "how many duplicate payouts did we end up with in the september incident?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("412")
        ),
        answer(
            "what's the rollback window for the ledger cutover?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("72 hours")
        ),
        answer(
            "what TTL did we settle on for idempotency keys?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("7 days")
        ),
        answer(
            "why is the fraud rules engine paused and when do we look at it again?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Sentinax", "2027-01-15")
        ),
        answer(
            "total incident time this quarter, in minutes?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("65"),
            lacks = listOf("220")
        ),
        answer(
            "which postmortem action items are still open across all incidents?",
            Kind.SEVERAL_NOTES,
            listOf("search", "tasks", "answer"),
            listOf("TTL", "detector", "replay", "queue depth", "jitter", "latency"),
            lacks = listOf("purge")
        ),
        answer(
            "which of the books I finished did I rate higher?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Ledgers at Scale")
        ),
        answer(
            "when would Amira start if she takes the offer?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("2027-01-11")
        ),
        answer(
            "what got carried over from sprint 46?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("PAY-388", "LED-201")
        ),
        answer(
            "when does Elena want the headcount case?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("2026-11-21")
        ),
        answer(
            "what signing bonus did we offer Amira?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("21300")
        ),
        answer(
            "how much did we pay Swarmline in 2025?",
            Kind.DOCUMENT,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("4100")
        ),
        answer(
            "what caused the card auth timeout?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("connection pool")
        )
    )
}
