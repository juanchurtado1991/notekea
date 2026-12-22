package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindAstronomyChanges {
    val all = listOf(
        change(
            "add a task to my treasurer list: send dues reminders by nov 20",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Treasurer Tasks", "dues reminders")
        ),
        change(
            "mark my messier marathon log as done (status)",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Messier Marathon 2026", "done")
        ),
        change(
            "tag the oct 24 log #galaxies",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("2026-10-24", "galaxies")
        ),
        change(
            "add to my nov 7 log: Uranus showed a tiny blue-green disk at 125x",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("2026-11-07", "blue-green")
        ),
        change(
            "write a note summing up my fall Ortiz Ranch sessions, objects and conditions",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "write_note", "propose"),
            listOf("NGC 891", "M13")
        ),
        change(
            "move Outreach into the Club folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Outreach", "Club")
        ),
        change(
            "rename Orders to Gear Orders",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Gear Orders")
        ),
        change(
            "push the Mesquite Middle School visit to 2026-12-04",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Mesquite", "2026-12-04")
        ),
        change(
            "tag every observing log with seeing 4 or better #steady",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "read", "read", "add_tag", "propose"),
            listOf("2026-09-14", "2026-10-24", "2026-11-07", "steady")
        ),
        change(
            "add a task in Treasurer Tasks to chase each member who hasn't paid dues",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "add_task", "propose"),
            listOf("Marisol Vega", "Carla Benitez", "Felix Moreno")
        ),
        change(
            "sign Priya up for the Fall Finale star party",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Priya", "Fall Finale")
        )
    )
}
