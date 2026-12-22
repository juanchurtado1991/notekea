package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Requests the Blind Apicultor vault cannot settle, and look-alikes whose words do settle them. */
internal object BlindApicultorAsks {
    val all = listOf(
        ask(
            "añade al presupuesto 2027 una partida de 150 € para una báscula",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Colmenas", "Ventas")
        ),
        ask(
            "apunta en la nota de Paco que ya ha pagado la cuota de 2027",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Jiménez", "Olmedo")
        ),
        ask(
            "ha subido 5 € la cuota del mercado, cámbiala en la nota",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Granada", "Motril")
        ),
        ask(
            "marca el pedido pendiente como enviado",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Vílchez", "Ortega")
        ),
        ask(
            "pasa la cita de la OCA a las 13:00",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("19")
        ),
        ask(
            "añade en la nota de Paco una tarea: devolverle las cajas de transporte",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Jiménez", "Olmedo")
        ),
        ask(
            "apunta en el tratamiento de Lanjarón que hubo que repetir la dosis",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("amitraz", "sublimado")
        ),
        ask(
            "marca como pagada la factura pendiente",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Alacena", "Herboristería")
        ),
        change(
            "apunta en la nota de Paco Olmedo que ya ha pagado la cuota de 2027",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Paco Olmedo"),
            lacks = listOf("Paco Jiménez")
        ),
        answer(
            "cuánto tengo para combustible en el presupuesto 2027 de ventas?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("310"),
            lacks = listOf("450")
        ),
        change(
            "el mercadillo de Motril empieza a las 18:00, cámbialo",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Motril", "18:00")
        ),
        change(
            "marca como pagadas las dos facturas pendientes",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "edit_note", "edit_note", "propose"),
            listOf("La Alacena de Lola", "Herboristería Romero")
        ),
        answer(
            "en qué pueblo vive cada uno de los dos Pacos?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "answer"),
            listOf("Pampaneira", "Lanjarón")
        )
    )
}
