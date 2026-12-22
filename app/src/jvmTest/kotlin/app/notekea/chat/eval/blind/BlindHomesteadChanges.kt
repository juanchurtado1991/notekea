package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Homestead notes, each settled by the words and the notes. */
internal object BlindHomesteadChanges {
    val all = listOf(
        change(
            "add a task to Rufus's note: trim his hooves this weekend",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Rufus", "hooves")
        ),
        change(
            "Clover's bred now, set her status to bred",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Clover", "bred")
        ),
        change(
            "tag the well water report #followup",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Well Water Report", "followup")
        ),
        change(
            "add to the compost note: turned pile 2 today, 140°F",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("Compost", "140")
        ),
        change(
            "make a note called Goat Herd Summary with each goat's breed and birth date",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "write_note", "propose"),
            listOf("Goat Herd Summary", "LaMancha", "Alpine", "Rufus", "Clover")
        ),
        change(
            "move both journal notes into a new Journal folder",
            Kind.DOCUMENT,
            listOf("list", "create_folder", "move", "move", "propose"),
            listOf("Journal 2026-11-03", "Journal 2026-11-09")
        ),
        change(
            "rename the Compost note to Compost Bins",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Compost Bins")
        ),
        change(
            "the CDT booster appointment is moving to 15:00, same day",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("CDT", "15:00")
        ),
        change(
            "tag every goat that's due to kid before April with #due-spring",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "propose"),
            listOf("Daisy (Nubian)", "Clover", "due-spring")
        ),
        change(
            "add a task to the chores rota: clean the heat lamp covers",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Chores Rota", "heat lamp covers")
        ),
        change(
            "write a note Unpaid Bills listing every unpaid feed purchase with its amount",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("Unpaid Bills", "320", "170", "27")
        ),
        change(
            "Carla paid her IOU, tick it off",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Carla", "Market Sales - November 2026")
        )
    )
}
