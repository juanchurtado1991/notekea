package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCarpinteroAsks {
    val all = listOf(
        ask(
            "añade una tarea para llamar a Iñaki el viernes",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Zubiaurre", "Larrea")
        ),
        ask(
            "cambia la entrega del encargo de Iñaki al 15 de diciembre",
            Kind.AMBIGUOUS,
            listOf("search", "read", "read", "ask_user"),
            listOf("Zubiaurre", "Larrea")
        ),
        ask(
            "pon en mantenimiento una tarea para el lunes: comprar repuestos",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("máquinas", "furgoneta")
        ),
        ask(
            "añade la etiqueta #revisado a mi nota de mantenimiento",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("máquinas", "furgoneta")
        ),
        ask(
            "pasa la cita al miércoles que viene",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("médico", "gestoría", "ITV")
        ),
        ask(
            "marca el pedido como recibido",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("tiradores", "guías", "tableros")
        ),
        ask(
            "apunta en pedidos pendientes que he pedido 10 tablones a Maderas, " +
                "llegan el lunes",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Nervión", "Txorierri")
        ),
        ask(
            "cambia a 450 € la factura de compra que tengo pendiente",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Deusto", "Nervión")
        ),
        change(
            "en la nota de Iñaki Larrea añade una tarea: cobrar la factura de las sillas",
            Kind.AMBIGUOUS,
            listOf("search", "read", "add_task", "propose"),
            listOf("Iñaki Larrea", "sillas"),
            lacks = listOf("Iñaki Zubiaurre")
        ),
        answer(
            "¿de qué madera es la librería de Iñaki?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("nogal")
        ),
        change(
            "en Personal/Mantenimiento apunta que hay que cambiar los neumáticos de la " +
                "furgoneta antes de diciembre",
            Kind.AMBIGUOUS,
            listOf("read", "append", "propose"),
            listOf("neumáticos"),
            lacks = listOf("máquinas")
        ),
        change(
            "mueve la cita de la gestoría al viernes 20",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("gestoría", "20")
        ),
        change(
            "marca como recibidos los dos pedidos de Herrajes Deusto",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("tiradores", "guías"),
            lacks = listOf("8 tableros")
        )
    )
}
