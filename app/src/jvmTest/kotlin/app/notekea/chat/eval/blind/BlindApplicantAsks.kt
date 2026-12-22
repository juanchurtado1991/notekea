package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindApplicantAsks {
    val all = listOf(
        ask(
            "add 'ask Dad to proofread' to my checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Application", "Scholarship")
        ),
        ask(
            "add a \$60 line for train tickets to my budget",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Visit", "Financial Aid")
        ),
        ask(
            "delete the parking line from my budget",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Visit", "Financial Aid")
        ),
        ask(
            "move my meeting with Ms. Lee to 15:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Grace Lee", "Hannah Lee")
        ),
        ask(
            "add to Ms. Lee's note that she's out sick next week",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Grace Lee", "Hannah Lee")
        ),
        ask(
            "push the interview to 17:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Northbridge", "Harbor Bay")
        ),
        ask(
            "change the campus visit time to 10:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Evergreen Ridge", "Olympic Coast", "Sound Valley")
        ),
        ask(
            "mark the why-us supplement as second draft",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Olympic Coast", "Evergreen Ridge")
        ),
        change(
            "add 'request final transcript' to my applications checklist",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Application", "request final transcript")
        ),
        change(
            "move the olympic coast interview to 19:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Olympic Coast", "19:00")
        ),
        answer(
            "how much is parking in both my budgets together?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("252")
        ),
        change(
            "move my session with hannah lee to 18:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Hannah Lee", "18:00"),
            lacks = listOf("grace lee")
        ),
        answer(
            "what did ms lee, my counselor at lakeview, say about ED?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("net price calculator"),
            lacks = listOf("41%")
        )
    )
}
