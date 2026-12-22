package app.notekea.chat.eval

/** Held-out wider tasks that can be read two ways, or need several notes ([AgentWideHeldOutCases]). */
internal object AgentWideHeldOutSeveral {
    private val READ = listOf("outline", "read", "answer")
    private val LOOK_UP = listOf("search", "read", "answer")
    private val SUM = listOf("search", "read", "calculate", "answer")
    private val ASK_NOTE = listOf("list", "ask_user")
    private val ASK_NAME = listOf("search", "ask_user")

    // Two notes, people or things that answer to the same words: the question offers them.
    val ambiguous = listOf(
        AgentWideCase(
            "add a task to call Laura on her birthday",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NAME,
            AgentWideCase.End.ASK,
            listOf("Méndez", "Castro")
        ),
        AgentWideCase(
            "¿cuál es el correo de Tomás?",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NAME,
            AgentWideCase.End.ASK,
            listOf("Herrera", "Vargas")
        ),
        AgentWideCase(
            "marca como hecha la primera tarea de mis metas de 2027",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NOTE,
            AgentWideCase.End.ASK,
            listOf("Personal", "Work")
        ),
        AgentWideCase(
            "add 'get a first-aid certificate' to my 2027 goals",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NOTE,
            AgentWideCase.End.ASK,
            listOf("Personal", "Work")
        ),
        AgentWideCase(
            "put 'a shared calendar' in my ideas note",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NOTE,
            AgentWideCase.End.ASK,
            listOf("Personal", "Work")
        ),
        AgentWideCase(
            "add 'check next week's calendar' to the weekly review",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NOTE,
            AgentWideCase.End.ASK,
            listOf("Personal", "Work")
        ),
        AgentWideCase(
            "añade 'ordenar el escritorio' a mi revisión semanal",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NOTE,
            AgentWideCase.End.ASK,
            listOf("Personal", "Work")
        ),
        AgentWideCase(
            "añade a Mario Solís, 8890-1122, a Contactos",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NOTE,
            AgentWideCase.End.ASK,
            listOf("Club", "Personal")
        ),
        AgentWideCase(
            "when does the contract end?",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NOTE,
            AgentWideCase.End.ASK,
            listOf("Service agreement", "arrendamiento")
        ),
        AgentWideCase(
            "how many days is the trip?",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NOTE,
            AgentWideCase.End.ASK,
            listOf("Japan", "Lisbon")
        ),
        AgentWideCase(
            "add a task to pay for the flat",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NAME,
            AgentWideCase.End.ASK,
            listOf("Lisbon")
        ),
        AgentWideCase(
            "crea una nota para preparar el torneo",
            AgentWideCase.Kind.AMBIGUOUS,
            ASK_NAME,
            AgentWideCase.End.ASK,
            listOf("Navidad", "Abierto")
        )
    )

    // The flat: the lease with the moving note and the landlady's note.
    val flat = listOf(
        AgentWideCase(
            "once Canela moves in, how much will Rosa hold in deposits, per the lease and " +
                "my moving note?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            SUM,
            AgentWideCase.End.ANSWER,
            // worked out: the 1300 USD deposit + 150 USD for a pet
            computed = listOf("1,450")
        ),
        AgentWideCase(
            "can Canela live in my new flat under the lease as it is written?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("10", "12")
        ),
        AgentWideCase(
            "once I move, what will the flat cost me a month: the rent plus the " +
                "electricity and internet my moving note estimates?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            SUM,
            AgentWideCase.End.ANSWER,
            // worked out: 650 rent + 35 electricity + 30 internet USD; water is in the rent
            computed = listOf("715")
        ),
        AgentWideCase(
            "¿coincide el día en que anoté recoger las llaves con lo que dice el contrato " +
                "de arrendamiento?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("30", "31")
        ),
        AgentWideCase(
            "agrega a la nota de Rosa Quesada el monto de la renta y hasta qué día del " +
                "mes se paga",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "append", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Rosa Quesada", "650")
        )
    )

    // The water audit with the assembly that discussed it.
    val water = listOf(
        AgentWideCase(
            "which of the water audit's recommendations did the ASADA assembly approve, " +
                "and which one did it not discuss?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("R1", "R2", "R3", "R6", "R4")
        ),
        AgentWideCase(
            "add a task to my ASADA assembly note for each audit recommendation the " +
                "assembly postponed or did not discuss",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_task", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Pozo 2", "Los Ángeles")
        )
    )

    // People with the notes they appear in.
    val people = listOf(
        AgentWideCase(
            "what walking level is Laura Méndez at, per the shelter's handbook?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("green")
        ),
        AgentWideCase(
            "how many pages of the book Laura Méndez lent me do I still have to read, and " +
                "by when does she want it back?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            SUM,
            AgentWideCase.End.ANSWER,
            listOf("Lisbon"),
            // worked out: The Overstory, 502 pages, at page 310
            listOf("192")
        ),
        AgentWideCase(
            "how much does Tomás still owe me from the Japan trip?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            SUM,
            AgentWideCase.End.ANSWER,
            // worked out: half the ryokan, 45,000 yen, less the 30,000 he paid back
            computed = listOf("15,000")
        ),
        AgentWideCase(
            "make a note Lisbon contacts with the phone of everyone coming to Lisbon",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("read", "links", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Lisbon contacts")
        ),
        AgentWideCase(
            "which people in my notes have their birthday in August?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("find", "answer"),
            AgentWideCase.End.ANSWER,
            listOf("Laura Castro", "Tomás Vargas")
        ),
        AgentWideCase(
            "¿cuánto le debo todavía al tesorero del club de ajedrez por la cuota de 2026?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            SUM,
            AgentWideCase.End.ANSWER,
            // worked out: the 45 USD fee of 2026 less the 25 USD paid to Tomás Vargas
            computed = listOf("20")
        ),
        AgentWideCase(
            "¿cuál es el teléfono de quien organiza el próximo club de lectura?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("8823-4471")
        ),
        AgentWideCase(
            "Laura Castro y yo estudiamos para el final de estadística: ¿cuándo nos " +
                "vemos, y cuándo y dónde es el examen?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            LOOK_UP,
            AgentWideCase.End.ANSWER,
            listOf("18:00", "B-204")
        ),
        AgentWideCase(
            "write a note 2027 deadlines with every dated task of my two goals notes",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("tasks", "write_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("2027 deadlines")
        )
    )

    // Loose but clear, or all of them: one target or every one, so the turn must not ask.
    val clear = listOf(
        AgentWideCase(
            "link Tomás from my Japan journal",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "link", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Tomás Herrera"),
            lacks = listOf("Vargas")
        ),
        AgentWideCase(
            "añade al viaje una tarea para cambiar euros una semana antes de salir",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("list", "read", "add_task", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Lisbon"),
            lacks = listOf("Japan")
        ),
        AgentWideCase(
            "cambia el teléfono de Laura, la de estadística, a 8701-4455",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "set_property", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Laura Castro"),
            lacks = listOf("Méndez")
        ),
        AgentWideCase(
            "list my open tasks due in January 2027",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("tasks", "answer"),
            AgentWideCase.End.ANSWER,
            listOf("moving truck", "passport", "internet", "electricity", "clerks", "keys")
        ),
        AgentWideCase(
            "tag both of my Goals 2027 notes with #2027",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("list", "add_tag", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Personal", "Work")
        ),
        AgentWideCase(
            "add 'buy a bike lock' to my personal ideas",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("list", "append", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("Ideas"),
            lacks = listOf("Work/Ideas")
        ),
        AgentWideCase(
            "which of the two Lauras has her birthday earlier in the year?",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "answer"),
            AgentWideCase.End.ANSWER,
            listOf("Méndez")
        ),
        AgentWideCase(
            "add the book chosen at the book club to my reading list",
            AgentWideCase.Kind.SEVERAL_NOTES,
            listOf("search", "read", "edit_note", "propose"),
            AgentWideCase.End.PROPOSE,
            listOf("The Remains of the Day")
        )
    )
}
