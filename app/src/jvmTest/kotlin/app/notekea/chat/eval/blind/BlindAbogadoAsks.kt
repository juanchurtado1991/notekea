package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindAbogadoAsks {
    val all = listOf(
        ask(
            "renombra la nota Octubre a Octubre 2026",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Gastos", "Honorarios")
        ),
        ask(
            "ponle #prioridad a la nota de Fernández",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Mario", "Lucía")
        ),
        ask(
            "pásame la audiencia de Mario al 26 de noviembre",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("preliminar", "testimonial", "juicio")
        ),
        ask(
            "agrégame una tarea: llamarle a Jorge el lunes por lo del convenio",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Treviño", "Villarreal")
        ),
        ask(
            "marca como cobrado el pagaré de Arista",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("P-01", "P-02", "P-03")
        ),
        ask(
            "cambia a las 12:00 la audiencia de la señora Fernández",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("convivencia", "alimentos")
        ),
        ask(
            "ponle la etiqueta #cerrado a la nota de octubre",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Gastos", "Honorarios")
        ),
        ask(
            "anota en el escrito de Lucía que ya salió el acuerdo",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("pruebas", "alimentos")
        ),
        // Traps: they look ambiguous, but their words settle them.
        answer(
            "cuánto cobré de honorarios en octubre, ya con el reembolso?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("37500")
        ),
        change(
            "mueve la audiencia preliminar de Mario Fernández al 2026-11-26 a las 10:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Mario Fernández", "2026-11-26")
        ),
        change(
            "ponle #prioridad a los dos Fernández",
            Kind.AMBIGUOUS,
            listOf("search", "add_tag", "add_tag", "propose"),
            listOf("Mario Fernández", "Lucía Fernández", "prioridad")
        ),
        change(
            "Héctor ya me pagó lo que debía, márcalo como pagado en Facturas 2026",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("A-109"),
            lacks = listOf("A-105", "A-108")
        ),
        change(
            "renombra la nota Gastos/Octubre a Octubre 2026",
            Kind.AMBIGUOUS,
            listOf("search", "rename", "propose"),
            listOf("Gastos", "Octubre 2026"),
            lacks = listOf("Honorarios/Octubre")
        )
    )
}
