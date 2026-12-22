package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle them. Written blind. */
internal object BlindCaregiverAsks {
    val all = listOf(
        ask(
            "add melatonin 3 mg at bedtime to the medications note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("dad", "mom")
        ),
        ask(
            "push dad's appointment back a week",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "put in Mike's note that he still has dad's spare house key",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Kowalski", "Harlan")
        ),
        ask(
            "cancel mom's appointment, she's got a cold",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "add flu shot done 2026-11-10 to the health summary",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("dad", "mom")
        ),
        ask(
            "change the aide's rate to $30 an hour",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Gloria", "Yvonne")
        ),
        ask(
            "mark dad's pending claim as approved",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user")
        ),
        ask(
            "log $300 from Mike today in the contributions, it's for groceries",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Kowalski", "Harlan")
        ),
        change(
            "add a task to Mike Harlan's note: return the transport wheelchair",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Mike Harlan", "wheelchair")
        ),
        change(
            "change the aide's tuesday hours to 10 to 2",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Yvonne", "Home Aides")
        ),
        change(
            "add a task to both medication notes: ask Owen about flu shot timing",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "add_task", "propose"),
            listOf("flu shot", "Medications")
        ),
        answer(
            "what time is mom's neurology appointment?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("15:45")
        ),
        answer(
            "how much did Mike Kowalski chip in for october?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("400")
        )
    )
}
