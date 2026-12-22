package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindTeacherAsks {
    val all = listOf(
        ask(
            "add a $45 line for printing to the budget",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("field trip", "department")
        ),
        ask(
            "mark Jayden as paid on the permission slips",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Morales", "Price")
        ),
        ask(
            "push the period 1 quiz back a day",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Amendments", "Freedmen")
        ),
        ask(
            "move the department meeting to Thursday",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Curriculum", "Budget")
        ),
        ask(
            "move my meeting with Jayden's parent to 4:30",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Morales", "Price")
        ),
        ask(
            "add a line to Jayden's note: great participation today",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Morales", "Price")
        ),
        ask(
            "move the parent meeting to Friday",
            Kind.AMBIGUOUS,
            listOf("read", "ask_user"),
            listOf("Morales", "Price", "Grant")
        ),
        ask(
            "move the unit test to the 25th",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Reconstruction", "Industrial")
        ),
        // Traps: they look ambiguous, but the words settle them.
        answer(
            "how much have I actually spent out of the department budget so far?",
            Kind.AMBIGUOUS,
            listOf("read", "calculate", "answer"),
            computed = listOf("1114"),
            lacks = listOf("1209", "1264")
        ),
        answer(
            "what's the biggest expense in the field trip budget?",
            Kind.AMBIGUOUS,
            listOf("read", "answer"),
            listOf("340"),
            lacks = listOf("540")
        ),
        change(
            "add a todo to Jayden Price's note: finish his recommendation letter",
            Kind.AMBIGUOUS,
            listOf("read", "add_task", "propose"),
            listOf("Jayden Price", "recommendation letter"),
            lacks = listOf("Jayden Morales")
        ),
        change(
            "move the meeting with Marcus Price to 16:30",
            Kind.AMBIGUOUS,
            listOf("read", "edit_note", "propose"),
            listOf("Parent Meetings", "Marcus Price", "16:30")
        ),
        change(
            "push the Freedmen's Bureau quiz to the 19th",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Freedmen", "19")
        )
    )
}
