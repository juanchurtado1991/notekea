package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the tattoo studio vault, each settled by the words and the notes. */
internal object BlindTattooStudioChanges {
    val all = listOf(
        change(
            "add a task to jonas wolf's note: send deposit reminder",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Jonas Wolf", "deposit reminder")
        ),
        change(
            "clara paid her deposit, update the deposits table",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Deposits", "Clara Hoffmann", "paid")
        ),
        change(
            "set the moth chest design to approved",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Moth chest", "approved")
        ),
        change(
            "tag every client with an unpaid deposit #deposit-due",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "propose"),
            listOf("Jonas Wolf", "Clara Hoffmann", "Nadia Kowalski", "deposit-due"),
            lacks = listOf("Priya Raman", "Theo Brandt")
        ),
        change(
            "add to my nov 10 journal: called the inspector, re-check confirmed",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("2026-11-10", "re-check confirmed")
        ),
        change(
            "make a note Re-inspection prep with what the inspector flagged and " +
                "when he comes back",
            Kind.LONG_NOTE,
            listOf("read", "write_note", "propose"),
            listOf("Re-inspection prep", "sharps container", "2027-01-19")
        ),
        change(
            "move the flash sheet into Designs/Archive",
            Kind.DOCUMENT,
            listOf("find", "move", "propose"),
            listOf("Flash sheet November", "Archive")
        ),
        change(
            "rename Script Aylin to Aylin collarbone script",
            Kind.DOCUMENT,
            listOf("find", "rename", "propose"),
            listOf("Script Aylin", "Aylin collarbone script")
        ),
        change(
            "push jonas becker's december session to 2026-12-12, same time",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Jonas Becker", "2026-12-12", "12:00")
        ),
        change(
            "link jonas becker's note to his koi design",
            Kind.SEVERAL_NOTES,
            listOf("read", "link", "propose"),
            listOf("Jonas Becker", "Koi back piece")
        ),
        change(
            "add to kenji's note: confirm flight for december",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Kenji Arata", "confirm flight")
        ),
        change(
            "tag the guest artists' notes #guest-artist",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "add_tag", "propose"),
            listOf("Rosa Mendel", "Kenji Arata", "guest-artist"),
            lacks = listOf("Dario Conti")
        )
    )
}
