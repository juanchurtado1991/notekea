package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Housing Coop vault, each clear from the words and the notes. */
internal object BlindHousingCoopChanges {
    val all = listOf(
        change(
            "add to my secretary tasks: send the December agenda to all members",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Secretary tasks", "December agenda")
        ),
        change(
            "set the boiler note's status to approved",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Boiler", "approved")
        ),
        change(
            "tag the facade project note #priority",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Facade project", "priority")
        ),
        change(
            "add to yesterday's log that Petra signed the Dachwerk contract",
            Kind.DOCUMENT,
            listOf("date", "search", "append", "propose"),
            listOf("2026-11-10", "signed")
        ),
        change(
            "make a note called Open invoices listing every unpaid contractor invoice " +
                "with its amount",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf(
                "Open invoices",
                "Dachwerk",
                "Lift-Tec",
                "Grünraum",
                "Kaminski",
                "2860",
                "685",
                "420",
                "1115"
            )
        ),
        change(
            "move the Insurance note into the Finance folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Insurance", "Finance")
        ),
        change(
            "rename Courtyard garden to Courtyard and garden committee",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Courtyard garden", "Courtyard and garden committee")
        ),
        change(
            "Kaminski gave us until 2026-12-15 for the stairwell lights invoice, " +
                "update it",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Kaminski", "2026-12-15")
        ),
        change(
            "tag every resident who still owes fees with #arrears",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("Okafor", "Stastny", "Eder", "arrears")
        ),
        change(
            "write a short reminder for Rudi Stastny with what he owes, " +
                "call the note Reminder 5B",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "write_note", "propose"),
            listOf("Reminder 5B", "397", "October")
        ),
        change(
            "add a task to the boiler note: get a second quote for a heat pump",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Boiler", "second quote")
        ),
        change(
            "link Jonas Eder's note to the Arrears note",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Jonas Eder", "Arrears")
        )
    )
}
