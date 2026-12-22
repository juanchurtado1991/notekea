package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFreelanceWriterChanges {
    val all = listOf(
        change(
            "add a todo to the rent pressure zones draft: get Grainne to confirm her quotes",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Rent pressure zones", "Grainne")
        ),
        change(
            "set the canal swimmers draft status to ready",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Canal swimmers", "ready")
        ),
        change(
            "Tom just said no to the seaweed pitch, mark it rejected",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Seaweed", "rejected")
        ),
        change(
            "log an expense for today: printer ink €18, equipment",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Expenses 2026", "printer ink", "18")
        ),
        change(
            "make a note called Money owed listing every unpaid invoice with its amount and" +
                " the total",
            Kind.DOCUMENT,
            listOf("read", "calculate", "write_note", "propose"),
            listOf(
                "Money owed",
                "INV-2026-034",
                "INV-2026-038",
                "INV-2026-041",
                "INV-2026-042"
            ),
            listOf("2520"),
            listOf("INV-2026-036")
        ),
        change(
            "write a note called Greenmoor sources listing each Greenmoor source and whether" +
                " they're on or off the record",
            Kind.SEVERAL_NOTES,
            listOf("find", "read", "write_note", "propose"),
            listOf("Greenmoor sources", "Declan Moran", "Peter Cullen", "Aoife Brady"),
            lacks = listOf("Declan Fitzgerald", "Grainne Walsh")
        ),
        change(
            "move the Declan Moran transcript into Sources",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Transcript", "Declan Moran", "Sources")
        ),
        change(
            "rename FOI requests to FOI log",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("FOI log")
        ),
        change(
            "tag every Greenmoor source who's off the record with #protect",
            Kind.SEVERAL_NOTES,
            listOf("find", "read", "add_tag", "add_tag", "propose"),
            listOf("Declan Moran", "Peter Cullen", "protect"),
            lacks = listOf("Declan Fitzgerald", "Grainne Walsh")
        ),
        change(
            "Ravi says the data centres invoice was paid yesterday, update it",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("INV-2026-038", "paid")
        ),
        change(
            "link my canal swimmers draft to Siobhan's note",
            Kind.SEVERAL_NOTES,
            listOf("search", "link", "propose"),
            listOf("Canal swimmers", "Siobhan Kerr")
        ),
        change(
            "add a task to Ciara's note to re-pitch the night bus piece on Monday",
            Kind.DOCUMENT,
            listOf("search", "date", "add_task", "propose"),
            listOf("Ciara Lynch", "night bus")
        )
    )
}
