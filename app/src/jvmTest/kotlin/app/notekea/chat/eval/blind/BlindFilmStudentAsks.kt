package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps whose words settle them. */
internal object BlindFilmStudentAsks {
    val all = listOf(
        ask(
            "add a task in Taylor's note to confirm the Day 1 call time",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Brooks", "Kim")
        ),
        ask(
            "set Jordan's status to confirmed",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ellis", "Pierce")
        ),
        ask(
            "move the meeting to 8pm",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("walkthrough", "camera test", "final prep")
        ),
        ask(
            "mark the pending permit as approved",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Pier", "Laundromat")
        ),
        ask(
            "set the budget note's status to final",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Production", "Grant")
        ),
        ask(
            "add a task to my schedule note: send it to Prof. Achebe",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("festival")
        ),
        ask(
            "push the pickup on the 19th to 15:00",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Lumen", "Sound Cave")
        ),
        ask(
            "change the lens on the scene 4 close-up to 85mm",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("phone", "coin")
        ),
        answer(
            "what's the DP Taylor's call time on Day 1?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("6:30")
        ),
        change(
            "set Jordan Pierce's status to confirmed",
            Kind.AMBIGUOUS,
            listOf("read", "set_property", "propose"),
            listOf("Jordan Pierce", "confirmed")
        ),
        change(
            "move the camera test to 11:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Camera test", "11:00")
        ),
        answer(
            "what's the total on the grant budget?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("4,800"),
            lacks = listOf("6155")
        ),
        change(
            "mark both pending permits as approved",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Westport Pier", "Laundromat")
        ),
        change(
            "push the Sound Cave pickup to 17:00",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Sound Cave", "17:00")
        )
    )
}
