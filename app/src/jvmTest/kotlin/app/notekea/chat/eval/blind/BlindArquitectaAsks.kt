package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Blind Arquitecta requests that must be asked back, then traps whose words settle them. */
internal object BlindArquitectaAsks {
    val all = listOf(
        ask(
            "sube el arriendo del presupuesto a $800.000",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("estudio", "personal")
        ),
        ask(
            "agrega una tarea a la nota de Muñoz: enviar planos firmados",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Rodrigo", "Patricia")
        ),
        ask(
            "cambia el correo de Jorge en su nota a jorge@obrasnuevas.cl",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Salinas", "Pizarro")
        ),
        ask(
            "corre la reunión con Rodrigo una hora más tarde",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("13", "19", "26")
        ),
        ask(
            "en la cotización de ventanas anota que piden 50% de anticipo",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Ventanas Andes", "Aluminios del Maipo", "Termopanel Sur")
        ),
        ask(
            "renombra Presupuesto a Presupuesto 2026",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("estudio", "personal")
        ),
        ask(
            "cambia el status del proyecto de Muñoz a pausado",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("La Reina", "Ñuñoa")
        ),
        ask(
            "marca la observación de la DOM como subsanada",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("rasante", "estacionamiento")
        ),
        ask(
            "cambia el monto de la cotización de Jorge a $5.900.000",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Salinas", "Pizarro")
        ),
        change(
            "sube el arriendo del presupuesto del estudio a $950.000",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("950.000")
        ),
        change(
            "agrega una tarea a Patricia Muñoz: enviar acta firmada a la DOM",
            Kind.AMBIGUOUS,
            listOf("search", "add_task", "propose"),
            listOf("Patricia Muñoz", "acta firmada"),
            lacks = listOf("Rodrigo Muñoz")
        ),
        answer(
            "cuál es el correo de Jorge Pizarro?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("jpizarro.obras@correo.cl")
        ),
        change(
            "mueve la reunión con Rodrigo del 19 a las 17:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Agenda noviembre", "17:00")
        ),
        answer(
            "cuánto cotizaron los dos Jorge para la ampliación de Ñuñoa?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("6.100.000", "5.750.000")
        )
    )
}
