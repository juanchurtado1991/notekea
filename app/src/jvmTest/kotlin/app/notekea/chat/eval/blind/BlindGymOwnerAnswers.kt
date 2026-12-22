package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions on the vault, three of which the notes do not answer. */
internal object BlindGymOwnerAnswers {
    val all = listOf(
        answer(
            "what's my net revenue for october after refunds?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("14019")
        ),
        answer(
            "what were my operating expenses in october?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("12506")
        ),
        answer(
            "what was the gym's operating profit in october, using revenue after refunds?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("1513")
        ),
        answer(
            "how much have i actually spent on equipment purchases this year?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("7246")
        ),
        answer(
            "who do i contact for a warranty claim on the air bikes?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Kyle Brenner")
        ),
        answer(
            "which active members are on the unlimited plan?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Priya Nandakumar", "Leah Whitford", "Olivia Brandt", "Grace Liang")
        ),
        answer(
            "how much a month do my active unlimited members bring in together?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("740")
        ),
        answer(
            "how soon does a member have to report an injury under the waiver?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("48 hours")
        ),
        answer(
            "how early do coaches have to be in before their first class?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("20 minutes")
        ),
        answer(
            "what time does athlete check-in open at the throwdown?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("7:15")
        ),
        answer(
            "how many days until the throwdown?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("24 days")
        ),
        answer(
            "how many days after marcus's freeze starts does it end?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("77 days")
        ),
        answer(
            "how much sponsor cash have we actually received for the throwdown?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("2100")
        ),
        answer(
            "how much is still owed to me on invoices?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("2045")
        ),
        answer(
            "what did the fire inspector want fixed?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("extinguisher", "chalk")
        ),
        answer(
            "which coach worked the most hours in october?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Ryan Okafor")
        ),
        answer(
            "how much was the october water bill?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("water bill was \$612", "water bill was 612")
        ),
        answer(
            "when does ryan okafor's L2 cert expire?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "answer"),
            lacks = listOf("level 2 expires on 2028-01-10", "l2 expires on 2028-01-10")
        ),
        answer(
            "how many athletes have registered for the throwdown so far?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            lacks = listOf("60 athletes have registered", "60 have registered")
        )
    )
}
