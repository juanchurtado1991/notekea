package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes proposed to the Blind Interior Design vault. */
internal object BlindInteriorDesignChanges {
    val all = listOf(
        change(
            "add a task to the clapham schedule: book the signage fitter",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Clapham Cafe", "signage fitter")
        ),
        change(
            "hannah lowe signed today, set her status to client",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Hannah Lowe", "status", "client")
        ),
        change(
            "tag every client with an unpaid invoice #owes",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "list", "add_tag", "propose"),
            listOf("Ravi Patel", "Meera Patel", "Hannah Lowe", "owes"),
            lacks = listOf("Tom Ashby")
        ),
        change(
            "start today's journal note with: Linden confirmed the Moss velvet reorder",
            Kind.DOCUMENT,
            listOf("list", "write_note", "propose"),
            listOf("journal", "Moss velvet reorder")
        ),
        change(
            "make a note Opening checklist in the clapham cafe folder " +
                "with the clapham orders still pending",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("Opening checklist", "Dome", "Teal", "Perch"),
            lacks = listOf("Bistro")
        ),
        change(
            "the hampstead linen came today, mark it delivered",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Oat", "delivered")
        ),
        change(
            "move Mood board - Hampstead into the hampstead townhouse project folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Mood board - Hampstead", "Hampstead Townhouse")
        ),
        change(
            "rename Colour palettes to Colour palettes 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Colour palettes 2026")
        ),
        change(
            "give oakbarrow a rating of 3",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Oakbarrow", "rating")
        ),
        change(
            "push sofia's islington slot to 2026-11-25",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Sofia", "2026-11-25")
        ),
        change(
            "write me a note Studio/Owed listing every unpaid invoice " +
                "with client and amount",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("INV-2026-044", "INV-2026-047", "INV-2026-050"),
            lacks = listOf("INV-2026-049")
        ),
        change(
            "update the hampstead schedule, the alcove shelves are smoked " +
                "sage paint now not oiled",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Smoked Sage", "alcove")
        )
    )
}
