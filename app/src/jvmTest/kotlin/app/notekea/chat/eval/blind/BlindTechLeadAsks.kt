package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTechLeadAsks {
    val all = listOf(
        ask(
            "add a task to the budget note: double-check the numbers before month end",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Hiring")
        ),
        ask(
            "move my 1:1 with Priya to Friday 11:00",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Raman", "Castell")
        ),
        ask(
            "reschedule Leo's interview to Monday at 10",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Brandt", "Ferraz")
        ),
        ask(
            "push the renewal back two weeks",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Swarmline", "Lintora")
        ),
        ask(
            "swap my next on-call week with Jonas",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("2026-11-16", "2026-12-07")
        ),
        ask(
            "push the payouts milestone back a week",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Beta", "GA")
        ),
        ask(
            "mark the open action item from the webhook postmortem as done",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("queue depth", "jitter")
        ),
        // Traps: they look ambiguous, but the words settle them.
        answer(
            "what's the total hiring budget for this year?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("30000")
        ),
        change(
            "add a task for Priya Castell: review the rollback plan by 2026-11-20",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Priya Castell", "2026-11-20"),
            lacks = listOf("Raman")
        ),
        // Two "Open questions" notes, but only the project-level one takes an ownership question.
        change(
            "add 'should Jonas own the cutover runbook?' to my open questions",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "add_task", "propose"),
            listOf("cutover runbook", "project"),
            lacks = listOf("Decisions")
        ),
        answer(
            "what time is the onsite with Leo?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("14:00"),
            lacks = listOf("10:30")
        ),
        answer(
            "when's my next on-call week?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("2026-11-23")
        ),
        change(
            "tag both Priyas' notes with #promo-cycle",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "add_tag", "propose"),
            listOf("Priya Raman", "Priya Castell", "promo-cycle")
        )
    )
}
