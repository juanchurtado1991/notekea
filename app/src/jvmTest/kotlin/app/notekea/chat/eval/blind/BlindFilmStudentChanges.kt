package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Film Student notes. */
internal object BlindFilmStudentChanges {
    val all = listOf(
        change(
            "add a task to the wrap checklist: return the slider to Lumen",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Wrap checklist", "slider")
        ),
        change(
            "draft 3 is final, set its status to locked",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Draft 3", "locked")
        ),
        change(
            "tag every location whose permit is still pending with #permit-pending",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "add_tag", "propose"),
            listOf("Westport Pier", "Laundromat on Oak", "permit-pending")
        ),
        change(
            "make me a Crew contacts note with every crew member's phone number",
            Kind.SEVERAL_NOTES,
            listOf(
                "search",
                "read",
                "read",
                "read",
                "read",
                "read",
                "write_note",
                "propose"
            ),
            listOf("Crew contacts", "323-555-0148", "213-555-0192", "818-555-0137"),
            lacks = listOf("310-555-0175")
        ),
        change(
            "rename Draft 2 notes to Draft 2 feedback",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Draft 2 feedback")
        ),
        change(
            "tag every crew member who hasn't signed their deal memo with #needs-memo",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "propose"),
            listOf("Taylor Kim", "Jordan Pierce", "needs-memo")
        ),
        change(
            "new note in Festivals called Deadlines: every festival I'm entering " +
                "with its deadline, soonest first",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf(
                "Deadlines",
                "Lantern Bay",
                "Ridgeview",
                "Night Owl",
                "Coastline"
            ),
            lacks = listOf("Sundown")
        ),
        change(
            "add to my Nov 10 journal: generator delivery confirmed with Valley Power",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("2026-11-10", "generator delivery confirmed")
        ),
        change(
            "bookmark the grant application",
            Kind.DOCUMENT,
            listOf("search", "bookmark", "propose"),
            listOf("Grant application")
        ),
        change(
            "move the scouting log into the Production folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Scouting log", "Production")
        ),
        change(
            "add a task to the wrap checklist to pay each rental that's still unpaid",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "add_task", "add_task", "add_task", "propose"),
            listOf("haze", "generator", "monitor")
        ),
        change(
            "change shot 4B's lens to 50mm",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("4B", "50mm")
        )
    )
}
