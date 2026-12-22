package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindInmueblesAsks {
    private val asks = listOf(
        ask(
            "cuánto suma el presupuesto 2027?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Finanzas", "Mantenimiento")
        ),
        ask(
            "mete 300 € de imprevistos en el presupuesto 2027",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Finanzas", "Mantenimiento")
        ),
        ask(
            "qué honorarios le cobro a Javier?",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ortega", "Lozano")
        ),
        ask(
            "añade una tarea para llamar a Javier el lunes",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Ortega", "Lozano")
        ),
        ask(
            "cuándo se le acaba el contrato a Laura?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Pons", "Benítez")
        ),
        ask(
            "Laura ya ha pagado noviembre, apúntalo",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Pons", "Benítez")
        ),
        ask(
            "cambia la visita de Jaén 9 a las 18:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Hugo Marín", "Sofía Llorente", "Bruno Esteve")
        ),
        ask(
            "cierra la incidencia de Toledo 14",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Humedad", "armario")
        ),
        ask(
            "a qué hora es la visita de Bravo Murillo?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Adriana Coll", "Martín Quiroga")
        )
    )

    private val traps = listOf(
        answer(
            "qué honorarios le cobro a Javier Lozano?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("95"),
            lacks = listOf("70")
        ),
        answer(
            "cuál es la partida más cara del presupuesto 2027 de mantenimiento?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("caldera", "2300"),
            lacks = listOf("autónomos")
        ),
        change(
            "cambia la visita del sábado de Jaén 9 a las 18:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Visitas Jaén 9", "18:00")
        ),
        answer(
            "cuándo se acaban los contratos de las dos Lauras?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "answer"),
            listOf("Pons", "Benítez", "2029", "2028")
        ),
        change(
            "Laura Benítez me ha pagado hoy noviembre, apúntalo en cobros",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Cobros 2026", "Laura Benítez"),
            lacks = listOf("Laura Pons")
        )
    )

    val all = asks + traps
}
