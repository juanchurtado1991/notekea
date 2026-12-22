package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests to ask back, then traps that only look ambiguous (Blind Fishing Charter). */
internal object BlindFishingCharterAsks {
    val all = listOf(
        ask(
            "log the bilge pump replacement in the maintenance note, 85 bucks",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "move bill's trip to the 21st",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Hanley", "Ostrander")
        ),
        ask(
            "tag bill's note #vip",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Hanley", "Ostrander")
        ),
        ask(
            "add a fill-up to the fuel log: 40 gallons at $4.80",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user")
        ),
        ask(
            "move the inspection to next friday",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("extinguisher", "life raft")
        ),
        ask(
            "push the big boat's appointment back a week",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("engine")
        ),
        ask(
            "change the deposit on the reef trip to $250",
            Kind.AMBIGUOUS,
            listOf("read", "read", "ask_user"),
            listOf("Hanley", "Marisol")
        ),
        ask(
            "switch the whitcomb trip to the skiff",
            Kind.AMBIGUOUS,
            listOf("read", "read", "ask_user"),
            listOf("offshore", "reef")
        ),
        change(
            "add to the skiff's maintenance note: replaced the bilge pump today, $85",
            Kind.AMBIGUOUS,
            listOf("read", "append", "propose"),
            listOf("Skiff", "bilge pump", "85")
        ),
        change(
            "tag Bill Ostrander's note #vip",
            Kind.AMBIGUOUS,
            listOf("read", "add_tag", "propose"),
            listOf("Bill Ostrander", "vip")
        ),
        change(
            "push the salt ledger engine service back a week",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Maintenance", "Engine service"),
            listOf("2026-11-23")
        ),
        answer(
            "when are both bills' next trips?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("Hanley", "Ostrander", "14", "19")
        ),
        change(
            "move the life raft repack to 2026-12-01",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Inspections", "2026-12-01")
        )
    )
}
