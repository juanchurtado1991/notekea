package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Choir vault, each clear from the words and the notes. */
internal object BlindChoirChanges {
    val all = listOf(
        change(
            "Kate Mills paid her subs tonight, tick her off",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Kate Mills")
        ),
        change(
            "the Calon Lân copies came today, mark that order received",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Calon Lân", "received")
        ),
        change(
            "paid the Penylan deposit this morning, update the bookings",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Penylan")
        ),
        change(
            "add a task to the plan for the 18th: hand out the new Calon Lân copies",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("2026-11-18", "Calon Lân")
        ),
        change(
            "set the spring concert to confirmed",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Spring Concert 2027", "confirmed")
        ),
        change(
            "tag the member note of everyone who still owes subs with #subs-due",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "list", "add_tag", "propose"),
            listOf("Dafydd Evans", "Dafydd Price", "Joanna Webb", "subs-due"),
            lacks = listOf("Gareth Lewis", "Rhian Morgan")
        ),
        change(
            "make a note called Concert night contacts with the numbers for the church, " +
                "the dress rehearsal hall and Owain",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf(
                "Concert night contacts",
                "029 2018 0644",
                "07700 900539",
                "07700 900184"
            )
        ),
        change(
            "move the 2026-11-04 rehearsal note into a new folder Rehearsals/Past",
            Kind.DOCUMENT,
            listOf("create_folder", "move", "propose"),
            listOf("Past", "2026-11-04")
        ),
        change(
            "rename the term plan to Autumn term 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Autumn term 2026")
        ),
        change(
            "Owain's fee for the winter concert is now £200, update it",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("200")
        ),
        change(
            "add tonight's attendance: 21 present, apologies from Kate Mills and Tom Ashby",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("2026-11-11", "Tom Ashby")
        ),
        change(
            "tag Rhian Morgan's note #soloist",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Rhian Morgan", "soloist")
        )
    )
}
