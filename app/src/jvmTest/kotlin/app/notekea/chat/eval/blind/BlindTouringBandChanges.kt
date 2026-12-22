package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTouringBandChanges {
    val all = listOf(
        change(
            "tag every venue note with an unpaid invoice #chase-payment",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "propose"),
            listOf("Lamplight Rooms", "Tyne Arches", "chase-payment"),
            lacks = listOf("Brickyard Social", "Northgate Hall")
        ),
        change(
            "set brickyard social's rating to 5",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Brickyard Social", "rating")
        ),
        change(
            "write a new note Leg Two Sheet with the dates, venues and who's on drums",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf(
                "Leg Two Sheet",
                "Signal Box",
                "Coal Exchange",
                "Hollow Arch",
                "Ollie Sato"
            ),
            lacks = listOf("Tyne Arches")
        ),
        change(
            "add a line to my 10 nov journal: Brickyard paid INV-043",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("2026-11-10", "INV-043")
        ),
        change(
            "move the saltmarsh offer into the Tour folder",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Saltmarsh Fest Offer", "Tour")
        ),
        change(
            "rename song ideas to Demos 2027",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Song Ideas", "Demos 2027")
        ),
        change(
            "change the newcastle fuel entry to £79, I misread the receipt",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Fuel Log", "79")
        ),
        change(
            "add a task to mags's note to send her the chord charts",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Mags Ferreira", "chord charts")
        ),
        change(
            "add a task to the tour note: send stage times to the hollow arch",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("UK Autumn Tour 2026", "stage times")
        )
    )
}
