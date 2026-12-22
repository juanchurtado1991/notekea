package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindPodcastChanges {
    val all = listOf(
        change(
            "set ep 144's status to edited",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("144", "edited")
        ),
        change(
            "tag every sponsor that still has an unpaid ad read with #overdue",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "propose"),
            listOf("Northfield Coffee", "Quillstack", "overdue")
        ),
        change(
            "add a task to Lucia's guest note: send her the studio address",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Lucia Ferraro", "studio address")
        ),
        change(
            "make a note for ep 146 from Dev's guest note and the pipeline",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Dev Raman", "Night-shift nurses")
        ),
        change(
            "rename Guest Wishlist to Guest Prospects",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Guest Prospects")
        ),
        change(
            "move the show notes template into a new Templates folder",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Show Notes Template", "Templates")
        ),
        change(
            "change Marguerite's recording to 17:00",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Marguerite Bell", "17:00")
        ),
        change(
            "add to yesterday's journal: Northfield wants a live read at the Dundas café " +
                "in December",
            Kind.DOCUMENT,
            listOf("date", "search", "append", "propose"),
            listOf("2026-11-10", "live read")
        ),
        change(
            "mic 2 is back from the shop today, it cost $85. note it in repairs",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Repairs", "85")
        ),
        change(
            "put a task in Quillstack's note to chase their unpaid invoice, with the " +
                "invoice number",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_task", "propose"),
            listOf("Quillstack", "INV-2026-031")
        ),
        change(
            "update the promo code in Harbourline's note to the new one Rob gave me",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "set_property", "edit_note", "propose"),
            listOf("Harbourline", "LONGTABLE15")
        ),
        change(
            "write me a note with what each sponsor still owes me from the ad reads log",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "calculate", "write_note", "propose"),
            listOf("Northfield", "Quillstack", "735"),
            listOf("850")
        )
    )
}
