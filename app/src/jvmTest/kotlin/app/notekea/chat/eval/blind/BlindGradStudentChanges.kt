package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Grad Student vault, each clear from the words and the notes. */
internal object BlindGradStudentChanges {
    val all = listOf(
        change(
            "add a task to my chapter 2 draft: redo figure 2.3 with error bars",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Chapter 2", "figure 2.3")
        ),
        change(
            "set the status of chapter 1 to review",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Chapter 1", "review")
        ),
        change(
            "tag the Mbeki paper #fieldwork",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Mbeki", "fieldwork")
        ),
        change(
            "log today's spawning: 2 females 2 males, fertilisation 85%",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Spawning log", "85"),
            listOf("2026-11-11")
        ),
        change(
            "make a note called LT50 comparison with my LT50 and both of Kowalski's values",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("LT50 comparison", "24.3", "25.8", "27.1")
        ),
        change(
            "rename Packing list to Fieldwork packing list",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Fieldwork packing list")
        ),
        change(
            "move the Tanaka methods paper into the Lab folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Tanaka", "Lab")
        ),
        change(
            "change the 2026-11-18 confocal booking to 15:00–18:00",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("2026-11-18", "15:00")
        ),
        change(
            "mark the formalin as paid in the lab budget",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Formalin", "paid")
        ),
        change(
            "tag every paper I rated 4 or higher with #core",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("Kowalski", "Arden", "Tanaka", "core"),
            lacks = listOf("Mbeki", "Fischer")
        ),
        change(
            "add #followup to every meeting note that still has an open action item",
            Kind.SEVERAL_NOTES,
            listOf("search", "tasks", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("2026-10-28", "2026-11-04", "2026-11-10", "followup"),
            lacks = listOf("2026-10-14")
        ),
        change(
            "write a Fieldwork contacts note: station manager's phone and Priya's email",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Fieldwork contacts", "555 0142", "p.nair@westmere.example")
        ),
        change(
            "finished the Fischer paper, set it to read with rating 3",
            Kind.DOCUMENT,
            listOf("search", "set_property", "set_property", "propose"),
            listOf("Fischer", "rating", "3")
        )
    )
}
