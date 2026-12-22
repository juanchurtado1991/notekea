package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindPodcastAsks {
    val all = listOf(
        ask(
            "add to Priya's note that she's away until January",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Nair", "Desai")
        ),
        ask(
            "push the recording back an hour",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Lucia", "Dev", "Marguerite")
        ),
        ask(
            "tick off the first item on my checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "mark Sam Whitford's invoice as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("142", "143")
        ),
        ask(
            "add a task to call Sam on Friday",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Whitford", "Osei")
        ),
        ask(
            "mark the Northfield read as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("141", "142")
        ),
        ask(
            "mark the guest who never replied as declined",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Felix", "Rosalind")
        ),
        ask(
            "add 'review these in January' to my rates note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("sponsor")
        ),
        change(
            "tag Priya Nair's guest note #returning-guest",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "propose"),
            listOf("Priya Nair", "returning-guest")
        ),
        change(
            "move Dev's recording to 11:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Dev Raman", "11:00")
        ),
        change(
            "add a task to Sam Osei's note: confirm Studio B for the 27th",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Sam Osei", "Studio B")
        ),
        change(
            "mark both unpaid Northfield reads as paid",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Northfield", "141", "142")
        ),
        answer(
            "how much do I owe Sam Whitford on invoices he has already sent?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("560")
        )
    )
}
