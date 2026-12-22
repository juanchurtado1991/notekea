package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered (or honestly not answered) from the caregiver vault. Written blind. */
internal object BlindCaregiverAnswers {
    val all = listOf(
        answer(
            "what dose of metoprolol is dad on now?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("25 mg")
        ),
        answer(
            "how many days between mom's hip surgery and her december ortho check?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("110 days")
        ),
        answer(
            "how many days has it been since mom fell?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("84 days")
        ),
        answer(
            "what's the total billed on dad's pending insurance claims?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2030")
        ),
        answer(
            "add up our share on mom's approved claims",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("565")
        ),
        answer(
            "whats the reference number for the lab claim appeal?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("R-77213")
        ),
        answer(
            "how much do I owe Gloria for november so far?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("518")
        ),
        answer(
            "how much does dad's account owe me back for november so far?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("221")
        ),
        answer(
            "total of the bills paid in november, after the pharmacy refund?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2186")
        ),
        answer(
            "how much have the Harlans put in since september, " +
                "counting Mike's hearing aid money?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1100")
        ),
        answer(
            "what did the pharmacy copays in the bills notes cost us in " +
                "october and november together, counting the refund?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("122")
        ),
        answer(
            "who has financial power of attorney for dad?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Theresa")
        ),
        answer(
            "which hospital should the ambulance take them to?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("St. Brendan")
        ),
        answer(
            "is mom allergic to any meds?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("sulfa")
        ),
        answer(
            "what's mom's average walking distance across her PT sessions?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("216")
        ),
        answer(
            "who stayed with mom the day Gloria was sick?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Denise")
        ),
        answer(
            "what's Dr. Okafor's office number?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            lacks = listOf("555-0150", "555-0167")
        ),
        answer(
            "how much is the stairlift going to cost?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("1890")
        ),
        answer(
            "what did mom score on her last MoCA?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            lacks = listOf("/30", "she scored a")
        )
    )
}
