package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHistoryThesisAsks {
    val all = listOf(
        ask(
            "add a task to Prof. Grant's note: sign the annual review form",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Alasdair", "Helen")
        ),
        ask(
            "rename my reading list note to Reading list 2026-27",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "move my NRS visit to the 26th",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Kirkcaldy", "Board of Trade")
        ),
        ask(
            "add to Callum's note that he came to office hours today",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Reid", "Baird")
        ),
        ask(
            "mark the archive request as arrived",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Kirkcaldy", "Humber Dock")
        ),
        ask(
            "move my tutorial to Room 3.11 from now on",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user")
        ),
        ask(
            "add a task to my conference note: book flights",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Utrecht", "Lisbon")
        ),
        ask(
            "add a task to my chapter draft: recheck the footnotes",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Chapter 1", "Chapter 4")
        ),
        change(
            "add a task to Alasdair Grant's note: send him the cut chapter 2 by 2026-11-20",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Alasdair Grant", "2026-11-20")
        ),
        change(
            "change Helen Grant's role to co-supervisor",
            Kind.AMBIGUOUS,
            listOf("search", "set_property", "propose"),
            listOf("Helen Grant", "co-supervisor")
        ),
        answer(
            "which tutorial group is Callum Baird in?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("Group B")
        ),
        answer(
            "what's the week 9 reading on my tutorial reading list?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("Bread and Ballots")
        ),
        change(
            "add a task to both Grants' notes: sign the annual review form",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Alasdair Grant", "Helen Grant")
        )
    )
}
