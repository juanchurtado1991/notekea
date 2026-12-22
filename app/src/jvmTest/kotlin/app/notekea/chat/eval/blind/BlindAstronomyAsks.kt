package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindAstronomyAsks {
    val all = listOf(
        ask(
            "set the Budget note's status to final",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("club", "gear")
        ),
        ask(
            "tick off everything on the checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("checklist")
        ),
        ask(
            "add a task to invite Dave to the Winter Solstice star party",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Kowalski", "Lindqvist")
        ),
        ask(
            "change Dave's phone to 520-555-0199",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Kowalski", "Lindqvist")
        ),
        ask(
            "mark the Night Sky Supply order as cancelled",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Barlow", "collimation cap")
        ),
        ask(
            "change the school visit to 7 pm",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Desert View", "Mesquite")
        ),
        ask(
            "move the Ortiz Ranch star party to the following Saturday",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Fall Finale", "New Year")
        ),
        ask(
            "add 'Jupiter's moons all in a row' to the backyard log",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("2026-10-03", "2026-11-07")
        ),
        ask(
            "the eyepiece order slipped, set its expected date to 2026-12-09",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("6 mm", "24 mm")
        ),
        answer(
            "what's Dave Lindqvist's number?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("520-555-0178"),
            lacks = listOf("520-555-0143")
        ),
        answer(
            "what's still unticked on my gear checklist?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("Red flashlight", "Hand warmers", "Warm jacket"),
            lacks = listOf("Sign-in sheet", "Projector")
        ),
        change(
            "add Dave Kowalski as a volunteer for the Dec 10 library event",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Outreach", "Kowalski")
        ),
        change(
            "change both school visits to start at 19:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Desert View", "Mesquite", "19:00")
        ),
        change(
            "set status final on the club budget",
            Kind.AMBIGUOUS,
            listOf("read", "set_property", "propose"),
            listOf("club", "final"),
            lacks = listOf("Gear/Budget")
        )
    )
}
