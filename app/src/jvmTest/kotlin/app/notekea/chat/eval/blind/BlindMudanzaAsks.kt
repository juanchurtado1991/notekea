package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Mudanza vault cannot settle, then traps whose words do settle them. */
internal object BlindMudanzaAsks {
    val all = listOf(
        ask(
            "mueve la cita al 26 de noviembre",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("biometría", "médico", "notaría")
        ),
        ask(
            "cambia la visita del 14 a las 12:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Leslieville", "High Park")
        ),
        ask(
            "añade 'llevar fotocopia de los pasaportes' al checklist",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("trámites")
        ),
        ask(
            "añade al presupuesto una partida de 200 para imprevistos",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("mudanza")
        ),
        ask(
            "apunta en la nota de Elena que la llamo el lunes",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Prats", "Kowalski")
        ),
        ask(
            "marca el piso como descartado",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Leslieville", "Davisville", "High Park")
        ),
        ask(
            "add 'buy a school uniform' to my kid's note",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Pau", "Martina")
        ),
        ask(
            "mark the moving quote as accepted",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Turia", "Oceanline")
        ),
        answer(
            "¿a qué hora es la cita de biometría?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("10:15")
        ),
        change(
            "cambia la visita de Davisville al 22 de noviembre, a la misma hora",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Davisville", "11:00")
        ),
        answer(
            "¿cuánto nos queda por pagar del presupuesto de la mudanza?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("925")
        ),
        answer(
            "¿qué teléfono tiene Elena Kowalski?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("555-0142"),
            lacks = listOf("418 275")
        ),
        change(
            "add 'buy winter boots' to both kids' notes",
            Kind.AMBIGUOUS,
            listOf("search", "append", "append", "propose"),
            listOf("Pau", "Martina")
        )
    )
}
