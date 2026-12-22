package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCafetalAnswers {
    val all = listOf(
        answer(
            "cuántos kg de fruta llevo cogidos en El Higuerón?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("830")
        ),
        answer(
            "cuánto entregué de La Quebrada sin contar lo que rechazaron?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("490")
        ),
        answer(
            "qué variedad hay sembrada en La Quebrada?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Obatá")
        ),
        answer(
            "cuántas cajuelas se cogieron en total la semana 45?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("179")
        ),
        answer(
            "a quién le debo todavía de la planilla de la semana 45?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("José Vindas", "Kendall Ortiz", "Rosa Zúñiga")
        ),
        answer(
            "cuánta plata me deben en facturas pendientes?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1515"),
            lacks = listOf("2475")
        ),
        answer(
            "cuántos días lleva sin pagar la factura pendiente de Doña Lidia?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("43 días")
        ),
        answer(
            "cuántos quintales tengo firmados en contratos esta cosecha?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("74")
        ),
        answer(
            "cuál fue el promedio de puntaje de las cuatro muestras de la catación?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("86")
        ),
        answer(
            "el Geisha llega al puntaje que pide Mauricio para el contrato?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("87", "89")
        ),
        answer(
            "cómo se llama la que viene a hacer la auditoría del sello?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Priscilla Chaves")
        ),
        answer(
            "cuántos días faltan para la auditoría del sello?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("69 días")
        ),
        answer(
            "si tengo un problema con la liquidación del beneficio, con quién hablo?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Olman Mena")
        ),
        answer(
            "cuántos metros de zona de protección pide el sello para la quebrada?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("10 m")
        ),
        answer(
            "cuánto gasté en la finca en octubre, sin contar lo de la casa?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("733")
        ),
        answer(
            "cuántos kg de oro dio Alto Palmira la cosecha pasada?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("714")
        ),
        answer(
            "cuántos quintales le vendo a Esteban este año?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("60")
        ),
        // The notes do not answer the next three.
        answer(
            "qué puntaje sacó El Higuerón en la catación del año pasado?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        ),
        answer(
            "a cuánto me vende el fungicida el agroservicio?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        ),
        answer(
            "cuál fue el rendimiento de Alto Palmira en la cosecha 2024-25?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer")
        )
    )
}
