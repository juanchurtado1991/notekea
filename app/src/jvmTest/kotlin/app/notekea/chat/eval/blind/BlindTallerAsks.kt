package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests that must be asked back, then traps that only look ambiguous. */
internal object BlindTallerAsks {
    val all = listOf(
        ask(
            "agrega a las facturas la de hoy por 350.000",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("client", "proveedor")
        ),
        ask(
            "agrégame una tarea para llamar a Ospina el lunes",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Carlos", "Lucía")
        ),
        ask(
            "corre la cita de Ospina para las 11",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Carlos", "Lucía")
        ),
        ask(
            "cancela la cita de Marta",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Swift", "Spark")
        ),
        ask(
            "cancela el pedido de Autopartes Laureles",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("repartición", "Batería")
        ),
        ask(
            "pasa la revisión del elevador una semana después, misma hora",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("mangueras", "aceite")
        ),
        ask(
            "ponle una tarea a Andrés de revisar el ruido del elevador",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Gómez", "Villa")
        ),
        ask(
            "agrega a la orden de Marta una nota: pide factura electrónica",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Spark", "Swift")
        ),
        ask(
            "renombra Facturas a Facturas 2026",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("client", "proveedor")
        ),
        answer(
            "¿cuánto me deben los clientes en facturas pendientes?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("787")
        ),
        change(
            "corre la cita de Lucía Ospina para las 16:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Lucía Ospina", "16:00"),
            lacks = listOf("carlos ospina")
        ),
        answer(
            "¿en qué barrio vive el Ospina del Mazda?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("Belén"),
            lacks = listOf("envigado")
        ),
        change(
            "agrega al final de las dos notas de facturas: revisado el 2026-11-11",
            Kind.AMBIGUOUS,
            listOf("search", "append", "append", "propose"),
            listOf("client", "proveedor", "revisado")
        ),
        change(
            "mueve la revisión de mangueras del elevador al 19 de noviembre, misma hora",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Elevador hidráulico", "mangueras", "09:00")
        )
    )
}
