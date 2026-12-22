package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFarmaciaAnswers {
    val all = listOf(
        answer(
            "cuántos días le quedan a la amoxicilina antes de vencer?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("39 días")
        ),
        answer(
            "cuánto suman los pedidos pendientes?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("853"),
            lacks = listOf("951")
        ),
        answer(
            "cuánto le debo en total a los proveedores?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("606"),
            lacks = listOf("1169", "1.169")
        ),
        answer(
            "de las facturas que no he pagado, cuál vence primero?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("A-1534")
        ),
        answer(
            "hay algún pedido pendiente que no llegue al mínimo del proveedor?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "read", "answer"),
            listOf("P-1195")
        ),
        answer(
            "cuánto llevo perdido en mermas este año, sin contar las devoluciones?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("281"),
            lacks = listOf("302")
        ),
        answer(
            "cuánto más vendí en octubre que en septiembre?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("530")
        ),
        answer(
            "quién firmó el registro del refri el día que pasó de 8 grados?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("Camila Rojas"),
            lacks = listOf("Camila Fuentes")
        ),
        answer(
            "quién tiene la llave de los controlados los sábados?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Camila Fuentes")
        ),
        answer(
            "según mis apuntes del reglamento, qué plazo tengo para responder un reclamo?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("15", "hábiles")
        ),
        answer(
            "cuál es el número del acta de la inspección de la Seremi?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("2026-VAL-0884")
        ),
        answer(
            "cuántos días faltan para la reinspección?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("22 días")
        ),
        answer(
            "cuando llegue el pedido de paracetamol, con cuántas cajas quedo?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("206")
        ),
        answer(
            "qué médico firmó más recetas retenidas en octubre?",
            Kind.DOCUMENT,
            listOf("read", "count", "answer"),
            listOf("Ortiz")
        ),
        answer(
            "en octubre, cuál es el promedio de boletas de las cuatro semanas de la tabla?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("834")
        ),
        answer(
            "cuál es el RUT de Pacífico Sur?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("76.418.220-3")
        ),
        answer(
            "cuánto le pago a Matías por hora?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("68.000")
        ),
        answer(
            "a qué hora llega el pedido de Austral?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("11:30", "12:00")
        )
    )
}
