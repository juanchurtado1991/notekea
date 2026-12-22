package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCafetalAsks {
    val all = listOf(
        ask(
            "agregá una línea de imprevistos de ₡50.000 al presupuesto",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("finca", "casa")
        ),
        ask(
            "pasame la cita para el 2026-12-02",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("dentista", "Solano")
        ),
        ask(
            "cancelá el pedido del agroservicio",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("canastos", "fungicida")
        ),
        ask(
            "anotá en la nota de Rodríguez que cambió de número de teléfono",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Esteban", "Mauricio")
        ),
        ask(
            "en la nota de José poné que mañana llega tarde",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Quirós", "Vindas")
        ),
        ask(
            "marcá como hecha la tarea pendiente de la certificación",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("bitácora", "rótulos")
        ),
        ask(
            "poné el contrato de Mauricio como cancelado",
            Kind.AMBIGUOUS,
            listOf("search", "read", "ask_user"),
            listOf("Quebrada")
        ),
        ask(
            "poné el status del lote como terminado",
            Kind.AMBIGUOUS,
            listOf("search", "ask_user"),
            listOf("Higuerón", "Quebrada")
        ),
        // Traps: they look ambiguous but the words settle them.
        change(
            "agregá una línea de imprevistos de ₡50.000 al presupuesto de la casa",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("imprevistos", "50.000")
        ),
        change(
            "pasame la cita del dentista para el 2026-12-02",
            Kind.AMBIGUOUS,
            listOf("search", "read", "edit_note", "propose"),
            listOf("dentista", "2026-12-02")
        ),
        answer(
            "cuál es el teléfono de Esteban Rodríguez?",
            Kind.AMBIGUOUS,
            listOf("search", "read", "answer"),
            listOf("2260-1184"),
            lacks = listOf("2541-0937")
        ),
        change(
            "anotá en las notas de los dos José que el sábado no se coge",
            Kind.AMBIGUOUS,
            listOf("search", "append", "append", "propose"),
            listOf("José Quirós", "José Vindas")
        )
    )
}
