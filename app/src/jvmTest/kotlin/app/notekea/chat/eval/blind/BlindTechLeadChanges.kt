package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTechLeadChanges {
    val all = listOf(
        change(
            "add a task to sprint 47: load test the payouts scheduler",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Sprint 47", "load test")
        ),
        change(
            "mark ADR-015 as accepted",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("ADR-015", "accepted")
        ),
        change(
            "tag The Calm Pager with #oncall",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("The Calm Pager", "oncall")
        ),
        change(
            "Amira accepted the offer today, add that to her note",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Amira Selby", "accepted")
        ),
        change(
            "new note Q4 incidents: each incident this quarter and its duration",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf(
                "Q4 incidents",
                "Webhook delays",
                "Card auth timeout",
                "47 min",
                "18 min"
            ),
            lacks = listOf("Duplicate payouts")
        ),
        change(
            "make an Archive folder and move the fraud rules engine note into it",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Fraud Rules Engine", "Archive")
        ),
        change(
            "rename sprint 47 to Sprint 47 - Payouts beta prep",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Payouts beta prep")
        ),
        change(
            "move Leo Ferraz's phone screen to 15:00",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Leo Ferraz", "15:00")
        ),
        change(
            "tag the note of every candidate still in the process with #active",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "add_tag", "propose"),
            listOf("Leo Brandt", "Leo Ferraz", "Amira Selby", "active"),
            lacks = listOf("Tomas Reyes")
        ),
        change(
            "add a 'schedule review' task to every ADR that's still proposed",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "add_task", "propose"),
            listOf("ADR-015", "ADR-016"),
            lacks = listOf("ADR-014")
        ),
        change(
            "mark the Lintora invoice as paid in the team budget",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Lintora", "paid")
        ),
        change(
            "link the duplicate payouts postmortem to ADR-013",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Duplicate payouts", "ADR-013")
        )
    )
}
