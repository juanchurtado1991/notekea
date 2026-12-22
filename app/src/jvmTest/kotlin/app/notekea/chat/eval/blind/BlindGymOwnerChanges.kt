package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the gym owner's notes that the words and the notes make clear. */
internal object BlindGymOwnerChanges {
    val all = listOf(
        change(
            "add a task to my wishlist to get quotes for a third ski erg",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Wishlist", "ski erg")
        ),
        change(
            "marcus is back early, set his status to active",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Marcus Bell", "active")
        ),
        change(
            "tag leah's note #competitor",
            Kind.DOCUMENT,
            listOf("read", "add_tag", "propose"),
            listOf("Leah Whitford", "competitor")
        ),
        change(
            "add to yesterday's journal: ordered the flywheel part for rower #3",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("2026-11-10", "flywheel")
        ),
        change(
            "make a note called October P&L with revenue after refunds, operating " +
                "expenses and profit for october",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "write_note", "propose"),
            listOf("October P&L"),
            listOf("14019", "12506", "1513")
        ),
        change(
            "move the volunteers note into the admin folder",
            Kind.DOCUMENT,
            listOf("read", "move", "propose"),
            listOf("Volunteers", "Admin")
        ),
        change(
            "rename trial signups to Leads",
            Kind.DOCUMENT,
            listOf("read", "rename", "propose"),
            listOf("Trial Signups", "Leads")
        ),
        change(
            "change hannah cole's plan to unlimited in the roster",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Member Roster", "Hannah Cole", "Unlimited")
        ),
        change(
            "tag every coach whose cpr card runs out this year with #renew-cpr",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "add_tag", "propose"),
            listOf("Ryan Delgado", "Jess Amari", "renew-cpr")
        ),
        change(
            "add a task in sponsors to chase each sponsor that hasn't paid yet",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Rocky Ridge Coffee", "Mesa Brewing")
        ),
        change(
            "set the throwdown note's status to confirmed",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Mile High Throwdown 2026", "confirmed")
        ),
        change(
            "link tomás's note to the liability waiver",
            Kind.DOCUMENT,
            listOf("read", "link", "propose"),
            listOf("Tomás Reyes", "Liability Waiver")
        )
    )
}
