package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindPhotographerChanges {
    val all = listOf(
        change(
            "tag every client with an unpaid invoice #unpaid",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "propose"),
            listOf("Hollis Family", "Jordan Ellis", "Teresa Vance", "unpaid"),
            lacks = listOf("Jordan Pike", "Priya Raman")
        ),
        change(
            "add a task to marcus's note to get his W-9",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Marcus Bell", "W-9")
        ),
        change(
            "priya gave me 5 stars, set the rating on her client note to 5",
            Kind.DOCUMENT,
            listOf("set_property", "propose"),
            listOf("Priya Raman", "rating")
        ),
        change(
            "add to jordan pike's note that the gala dress code is black tie",
            Kind.DOCUMENT,
            listOf("append", "propose"),
            listOf("Jordan Pike", "black tie")
        ),
        change(
            "make a note Ellis Wedding Brief with the date, venue, where to park " +
                "and who's second shooting",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "read", "write_note", "propose"),
            listOf("Ellis Wedding Brief", "Magnolia Hall", "lot C", "Marcus Bell")
        ),
        change(
            "move calder reyes into an Archive folder, he cancelled",
            Kind.DOCUMENT,
            listOf("create_folder", "move", "propose"),
            listOf("Calder Reyes", "Archive")
        ),
        change(
            "rename my wishlist to Gear Wishlist 2027",
            Kind.DOCUMENT,
            listOf("rename", "propose"),
            listOf("Gear Wishlist 2027")
        ),
        change(
            "brightline headshots now start at 08:30, fix the schedule",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Brightline", "08:30")
        ),
        change(
            "add color checker card to my packing list",
            Kind.DOCUMENT,
            listOf("add_task", "propose"),
            listOf("Packing List", "color checker")
        ),
        change(
            "teresa just paid her deposit, mark it paid in my invoices",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Teresa", "paid")
        ),
        change(
            "add a 'confirm final headcount' task to every client whose booking " +
                "in Bookings 2026 is still to come this month and not cancelled",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_task", "add_task", "propose"),
            listOf("Brightline Dental", "Jordan Pike", "confirm final headcount"),
            lacks = listOf("Calder Reyes", "Jordan Ellis")
        ),
        change(
            "finished 120 more hollis edits, update the backlog",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Hollis"),
            listOf("300")
        )
    )
}
