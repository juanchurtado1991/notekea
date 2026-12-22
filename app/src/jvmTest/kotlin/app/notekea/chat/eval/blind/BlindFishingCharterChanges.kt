package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Fishing Charter vault, each one settled by its words and the notes. */
internal object BlindFishingCharterChanges {
    val all = listOf(
        change(
            "add buy 10 bags of ice for the 14th to my to do list",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("To do", "10 bags of ice")
        ),
        change(
            "pelican grove paid invoice PG-1108, mark their balance as paid",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Pelican Grove Realty", "balance")
        ),
        change(
            "tag marisol's note #rebooked",
            Kind.DOCUMENT,
            listOf("read", "add_tag", "propose"),
            listOf("Marisol Vega", "rebooked")
        ),
        change(
            "make a new note in Clients called Bill Ostrander trips with all his " +
                "booked trips from now through next may, date and trip type",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf("Bill Ostrander trips", "offshore", "tarpon"),
            lacks = listOf("Bill Hanley")
        ),
        change(
            "move the waitlist into Admin",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Waitlist", "Admin")
        ),
        change(
            "rename Tarpon season 2027 to Tarpon season May 2027",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Tarpon season May 2027")
        ),
        change(
            "Bill Ostrander just paid the 400 deposit for the 19th, " +
                "update the november bookings",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("November 2026", "400")
        ),
        change(
            "tag every client note whose balance is unpaid with #balance-due",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "add_tag", "add_tag", "propose"),
            listOf("Pelican Grove Realty", "Whitcomb", "balance-due"),
            lacks = listOf("Bill Hanley", "Marisol Vega")
        ),
        change(
            "renewed my CPR cert, new expiry is 2028-12-03, update it",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Licenses", "2028-12-03")
        ),
        change(
            "kenny's working the 14th, add a row for him in november crew pay " +
                "at his rate, not paid yet",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Crew pay November", "200"),
            lacks = listOf("$180")
        ),
        change(
            "give the 11-08 catch log a rating of 4",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("2026-11-08", "rating")
        ),
        change(
            "bookmark the insurance policy",
            Kind.DOCUMENT,
            listOf("search", "bookmark", "propose"),
            listOf("Insurance policy")
        )
    )
}
