package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHealthLogAsks {
    val all = listOf(
        // Asks: the words name one thing and the vault has several that fit equally.
        ask(
            "add sunscreen to my checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Race", "Gear")
        ),
        ask(
            "what's on my weekly plan for thursday?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Training", "Nutrition")
        ),
        ask(
            "what time is my appointment with sarah next week?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Whitlock", "Delgado")
        ),
        ask(
            "add a task to call mike about saturday's long run",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Brenner", "Osei")
        ),
        ask(
            "what did mike say about my cadence?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Brenner", "Osei")
        ),
        ask(
            "move my doctor appointment to friday",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Delgado", "Petrov")
        ),
        ask(
            "move my physio appointment to 8:00 instead of 7:30",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("2026-11-13", "2026-11-20")
        ),
        ask(
            "cancel my pending order",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("4471", "4503")
        ),
        // Traps: they look ambiguous, but the words settle them.
        change(
            "add sunscreen to my race-day checklist",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Race", "sunscreen")
        ),
        answer(
            "what's dinner on thursday in my weekly plan?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("salmon")
        ),
        answer(
            "when do I see sarah delgado next?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("9:15")
        ),
        answer(
            "when's my next physio session?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("7:30", "13")
        ),
        answer(
            "how much did I pay for my trail shoes?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("145")
        ),
        change(
            "add a task to both mikes' notes: send them the spring race calendar",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "add_task", "propose"),
            listOf("Brenner", "Osei", "race calendar")
        )
    )
}
