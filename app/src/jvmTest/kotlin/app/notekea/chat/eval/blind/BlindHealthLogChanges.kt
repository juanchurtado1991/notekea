package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindHealthLogChanges {
    val all = listOf(
        change(
            "tag everyone I still owe money with #owed",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "add_tag", "propose"),
            listOf("Sarah Whitlock", "Priya Raman", "Mike Osei", "owed")
        ),
        change(
            "add a task to my supplements note to restock anything with fewer than " +
                "10 servings left",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Supplements", "Iron", "Collagen"),
            lacks = listOf("Fish oil")
        ),
        change(
            "write a new note Upcoming Appointments with all my upcoming doctor, " +
                "physio and dietitian appointments",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf(
                "Upcoming Appointments",
                "2026-11-13",
                "2026-11-19",
                "2026-11-24",
                "2026-12-03"
            )
        ),
        change(
            "log today's run in my november log: 4.0 mi in 41:20, pace 10:20, knee pain 1",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("November 2026", "41:20")
        ),
        change(
            "set the status of my front range marathon note to training",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Front Range Marathon", "training")
        ),
        change(
            "rename my hydration note to Hydration Plan",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Hydration Plan")
        ),
        change(
            "move the strength routine note into the Health folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Strength Routine", "Health")
        ),
        change(
            "tag my sleep log #recovery",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Sleep Log", "recovery")
        ),
        change(
            "add a task to my front range marathon note: book a hotel near the start",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Front Range Marathon", "hotel")
        ),
        change(
            "add 'ice after long runs' to my home exercises as a task",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Home Exercises", "ice after long runs")
        ),
        change(
            "link my lab results from the supplements note",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Supplements", "Lab Results")
        ),
        change(
            "the winter tights came today, mark that order delivered",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("4480", "delivered")
        )
    )
}
