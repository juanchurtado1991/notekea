package app.notekea.chat.eval

/** Held-out wider tasks over the newer long notes of `Agent Eval` ([AgentWideHeldOutCases]). */
internal object AgentWideHeldOutLongNotes {
    private val READ = listOf("outline", "read", "answer")
    private val LOOK_UP = listOf("search", "read", "answer")
    private val SUM = listOf("search", "read", "calculate", "answer")
    private val ASK_NOTE = listOf("list", "ask_user")
    private val ASK_NAME = listOf("search", "ask_user")

    // The statistics course's lecture notes, week by week.
    val course = listOf(
        AgentWideCase(
            "in my statistics lecture notes, what z value do we use for a 95 % confidence " +
                "interval?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("1.96")
        ),
        AgentWideCase(
            "how many points are all the homeworks in my statistics notes worth together?",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "digest", "calculate", "answer"),
            AgentWideCase.End.ANSWER,
            // worked out: 3 × 10 + 3 × 15 + 3 × 20 + 3 × 25
            computed = listOf("210")
        ),
        AgentWideCase(
            "when and where is the final exam of my statistics course, and what may I " +
                "bring?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("B-204", "A4")
        ),
        AgentWideCase(
            "write a note Regression cheat sheet from the regression weeks of my " +
                "statistics notes",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "read", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Regression cheat sheet")
        ),
        AgentWideCase(
            "what p-value did the coffee-tasting example in my statistics notes give?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("0.03")
        ),
        AgentWideCase(
            "what grade do I need to pass my statistics course, per my lecture notes?",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("search", "answer"),
            AgentWideCase.End.ANSWER,
            lacks = listOf("70")
        ),
        AgentWideCase(
            "en mis apuntes de estadística, ¿con qué datos trabajamos la semana de ANOVA?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("Coto Brus")
        )
    )

    // The Japan journal, day by day.
    val journal = listOf(
        AgentWideCase(
            "where did I lose my umbrella in Japan?",
            AgentWideCase.Kind.LONG_NOTE,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("Ginza line")
        ),
        AgentWideCase(
            "what do the daily Spent figures of my Japan journal add up to?",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "digest", "calculate", "answer"),
            AgentWideCase.End.ANSWER,
            // worked out: the 14 days' figures, 6,400 + 9,800 + … + 3,600 yen
            computed = listOf("124,900")
        ),
        AgentWideCase(
            "what train did we take from Tokyo to Kyoto, and how long was the ride?",
            AgentWideCase.Kind.LONG_NOTE,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("Nozomi")
        ),
        AgentWideCase(
            "write a note Japan restaurants with every restaurant in my Japan journal and " +
                "its city",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "digest", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Japan restaurants")
        ),
        AgentWideCase(
            "en mi diario de Japón, ¿desde dónde vimos por fin el Fuji?",
            AgentWideCase.Kind.LONG_NOTE,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("Oishi")
        ),
        AgentWideCase(
            "how far did we cycle around Lake Kawaguchi, per my Japan journal?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("18")
        ),
        AgentWideCase(
            "what did we do on the last morning before the airport, per my Japan journal?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("Yanaka")
        ),
        AgentWideCase(
            "who paid the ryokan in Kyoto, and how much does Tomás owe for it, per my " +
                "journal?",
            AgentWideCase.Kind.LONG_NOTE,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("45,000")
        )
    )

    // The chess club's minutes of the year, in Spanish.
    val minutes = listOf(
        AgentWideCase(
            "en las actas del club de ajedrez, ¿quién ganó el torneo interno de junio?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("Rodrigo Chacón")
        ),
        AgentWideCase(
            "según la última acta del club de ajedrez, ¿cuánto dinero quedó en caja?",
            AgentWideCase.Kind.LONG_NOTE,
            READ,
            AgentWideCase.End.ANSWER,
            listOf("412")
        ),
        AgentWideCase(
            "¿cuántos socios nuevos entraron al club de ajedrez en 2026, según las actas?",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "digest", "calculate", "answer"),
            AgentWideCase.End.ANSWER,
            // worked out: 2 + 1 + 0 + 3 + 1 + 2 + 4 + 0 + 1 + 2, January to October
            computed = listOf("16")
        ),
        AgentWideCase(
            "haz una nota Acuerdos del club 2026 con los acuerdos de cada acta del club " +
                "de ajedrez",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "digest", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Acuerdos del club 2026")
        ),
        AgentWideCase(
            "¿en qué acta se acordó subir la cuota anual del club de ajedrez, y a cuánto?",
            AgentWideCase.Kind.LONG_NOTE,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("septiembre", "60")
        ),
        AgentWideCase(
            "¿cuánto gastó el club de ajedrez en tableros y relojes en 2026, según las " +
                "actas?",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("search", "read", "calculate", "answer"),
            AgentWideCase.End.ANSWER,
            // worked out: 4 × 18 boards + 3 × 35 clocks + 2 × 35 clocks USD
            computed = listOf("247")
        ),
        AgentWideCase(
            "in the chess club minutes, which session had the most members present, and " +
                "how many?",
            AgentWideCase.Kind.LONG_NOTE,
            listOf("outline", "digest", "answer"),
            AgentWideCase.End.ANSWER,
            listOf("23")
        )
    )
}
