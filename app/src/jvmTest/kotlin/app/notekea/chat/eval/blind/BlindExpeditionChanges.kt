package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindExpeditionChanges {
    val all = listOf(
        change(
            "add 'buy spare headlamp batteries' to my packing checklist",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Packing Checklist", "headlamp batteries")
        ),
        change(
            "set the insurance policy status to active",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Insurance Policy", "active")
        ),
        change(
            "tag everyone on the team who hasn't sent their medical form " +
                "with #missing-form",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "add_tag", "propose"),
            listOf("Alex Kowalski", "Priya Raman", "missing-form"),
            lacks = listOf("Alex Moreno")
        ),
        change(
            "log today's hike in my training log: Green Mountain, 2450 ft gain, " +
                "5.1 mi, 2h50",
            Kind.LONG_NOTE,
            listOf("read", "edit_note", "propose"),
            listOf("Training Log", "Green Mountain", "2450")
        ),
        change(
            "write a note called Outstanding Payments with everything I still have to pay " +
                "from the expedition budget and the permits",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "write_note", "propose"),
            listOf("Outstanding Payments", "Outfitter balance", "Kathmandu hotel", "TIMS")
        ),
        change(
            "move Vaccinations into the Expedition folder",
            Kind.DOCUMENT,
            listOf("move", "propose"),
            listOf("Vaccinations", "Expedition")
        ),
        change(
            "rename the Elbert note to Mount Elbert 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Mount Elbert 2026")
        ),
        change(
            "tag the itinerary with #acclimatization",
            Kind.DOCUMENT,
            listOf("add_tag", "propose"),
            listOf("Itinerary", "acclimatization")
        ),
        change(
            "give the Longs Peak note a rating of 5",
            Kind.DOCUMENT,
            listOf("set_property", "propose"),
            listOf("Longs Peak", "rating")
        ),
        change(
            "link the gear list from Alex Moreno's note, he's lending me the ice axe",
            Kind.DOCUMENT,
            listOf("read", "link", "propose"),
            listOf("Alex Moreno", "Gear List")
        ),
        change(
            "paid the TIMS card today, mark it paid",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Permits and Fees", "TIMS")
        ),
        change(
            "for each gear item I still need to buy, add a task to buy it in my " +
                "packing checklist",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "add_task", "propose"),
            listOf("Sleeping pad", "Glacier glasses", "Summit mittens"),
            lacks = listOf("Gaiters")
        )
    )
}
