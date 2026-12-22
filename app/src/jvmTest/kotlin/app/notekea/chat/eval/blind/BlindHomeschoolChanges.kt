package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Homeschool vault, each clear from the words and the notes. */
internal object BlindHomeschoolChanges {
    val all = listOf(
        change(
            "add a task to the Tui Bush note: ring the sanctuary about the adult price",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Tui Bush", "ring the sanctuary")
        ),
        change(
            "set Isla's weekly plan status to done",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Isla", "done")
        ),
        change(
            "tag the trips we've already been on with #done-trip",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "add_tag", "add_tag", "propose"),
            listOf("Glowworm", "Harbourside", "done-trip")
        ),
        change(
            "start today's journal: co-op cancelled, rained all morning",
            Kind.DOCUMENT,
            listOf("list", "date", "write_note", "propose"),
            listOf("rained all morning"),
            listOf("2026-11-11")
        ),
        change(
            "Finn finished Moa Bones, mark it in the book list",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Moa Bones", "finished")
        ),
        change(
            "rename the Science fair note to Science fair 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Science fair 2026")
        ),
        change(
            "change Ruby's dentist appt to 10:45",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Ruby", "10:45")
        ),
        change(
            "tag the progress notes that are still drafts with #to-finish",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "add_tag", "add_tag", "propose"),
            listOf("Isla", "Finn", "to-finish")
        ),
        change(
            "make a new note Trip costs 2026 with each trip we've been on and what it " +
                "cost after refunds",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "calculate", "write_note", "propose"),
            listOf("Trip costs 2026", "Glowworm", "Harbourside", "220"),
            listOf("131")
        ),
        change(
            "add \$35 of stationery to the curriculum budget, dated today",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "edit_note", "propose"),
            listOf("35", "stationery")
        ),
        change(
            "put Hannah Sorensen's piano recital in my appointments",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "edit_note", "propose"),
            listOf("recital", "14:00")
        ),
        change(
            "update the observatory note with the new start time",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "edit_note", "propose"),
            listOf("20:30")
        )
    )
}
