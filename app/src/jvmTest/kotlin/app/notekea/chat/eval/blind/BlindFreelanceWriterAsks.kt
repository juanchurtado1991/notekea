package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFreelanceWriterAsks {
    val all = listOf(
        ask(
            "what's Declan's number?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Moran", "Fitzgerald")
        ),
        ask(
            "add a task to send Declan his quotes to check",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Moran", "Fitzgerald")
        ),
        ask(
            "move the interview to 4pm",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Fitzgerald", "Cullen", "Brady")
        ),
        ask(
            "what's the next date on my timeline?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Research", "Book")
        ),
        ask(
            "add a section called Open questions at the end of my outline",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Research", "Book")
        ),
        ask(
            "push the Northlight deadline back a week",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Canal swimmers", "Greenmoor")
        ),
        ask(
            "add a follow-up task for the pending pitch",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("night bus", "Seaweed", "Courts Service")
        ),
        ask(
            "mark the overdue invoice as paid",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("INV-2026-034", "INV-2026-038")
        ),
        ask(
            "change the transcription service expense to €75",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("August", "September", "October")
        ),
        // Traps: they look ambiguous, but their words settle them.
        answer(
            "what's Declan Moran's number?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("087 214 6630"),
            lacks = listOf("085 903 1172")
        ),
        change(
            "add to the research timeline: 2026-11-03 FOI-03 released, 14 pages of" +
                " complaints",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Timeline", "2026-11-03", "FOI-03")
        ),
        change(
            "tag both Declans with #followup",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "add_tag", "propose"),
            listOf("Declan Moran", "Declan Fitzgerald", "followup")
        ),
        change(
            "move the Peter Cullen interview to 16:00, same day",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Peter Cullen", "16:00")
        ),
        answer(
            "if every chapter in the book outline runs 9,000 words, what's the total?",
            Kind.AMBIGUOUS,
            listOf("read", "count", "calculate", "answer"),
            computed = listOf("81000")
        )
    )
}
