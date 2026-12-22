package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions for the resident doctor vault, answered from the notes. */
internal object BlindResidentDoctorAnswers {
    val all = listOf(
        answer(
            "how many days till step 3 day 1?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("71 days")
        ),
        answer(
            "whats the average of my timed practice forms",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("66"),
            lacks = listOf("average is 68")
        ),
        answer(
            "when do I present my abstract?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("14:30")
        ),
        answer(
            "how much do I owe on my federal loans in total right now?",
            Kind.LONG_NOTE,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("204295"),
            lacks = listOf("202580")
        ),
        answer(
            "how many more qualifying payments do I need for PSLF?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("89")
        ),
        answer(
            "what time is weekend sign-out on CCU?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("06:30"),
            lacks = listOf("weekend sign-out is at 07:00")
        ),
        answer(
            "how many hours of call do I have left this month?",
            Kind.DOCUMENT,
            listOf("read", "date", "calculate", "answer"),
            computed = listOf("72")
        ),
        answer(
            "how many days from when I submitted the abstract to my poster session?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("81 days")
        ),
        answer(
            "what do my monthly expenses add up to, not counting loan payments?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2339"),
            lacks = listOf("2836")
        ),
        answer(
            "what did Daniel Kim say I need to work on?",
            Kind.SEVERAL_NOTES,
            listOf("read", "links", "read", "answer"),
            listOf("commit")
        ),
        answer(
            "how many percentile points did I go up on the ITE vs last year",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("35")
        ),
        answer(
            "how much moonlighting money am I still owed?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("2420")
        ),
        answer(
            "what grew in the blood cultures in my endocarditis case?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("faecalis")
        ),
        answer(
            "how much can I get from the travel grant?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("1500")
        ),
        answer(
            "how many CCS cases was I aiming to do before the exam?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("36")
        ),
        answer(
            "what was my step 3 score?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("your step 3 score was", "you passed step 3")
        ),
        answer(
            "what time is my return flight from chicago?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("return flight is at 08:15", "return flight leaves at 08:15")
        ),
        answer(
            "what was the patient's name in the DKA case?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("the patient's name is", "the patient's name was")
        )
    )
}
