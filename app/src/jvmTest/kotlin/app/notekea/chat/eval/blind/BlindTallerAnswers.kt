package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions the Blind Taller notes answer, and three they do not. */
internal object BlindTallerAnswers {
    val all = listOf(
        answer(
            "¿cuánto le debo a Lubricantes Antioquia?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("176"),
            lacks = listOf("409")
        ),
        answer(
            "cuánto le debo a proveedores sin contar lo de Frenos y Embragues",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("588"),
            lacks = listOf("1478", "1.478")
        ),
        answer(
            "¿cuántos días faltan para que se venza la AL-5602?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("9 días")
        ),
        answer(
            "¿en cuánto salieron los repuestos del Spark de Marta?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("193"),
            lacks = listOf("289")
        ),
        answer(
            "¿cuánto gasté en servicios públicos en octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("635")
        ),
        answer(
            "cuánto suman las comisiones de esta quincena",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("438")
        ),
        answer(
            "¿cuántos días faltan para pagar la quincena?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("2 días")
        ),
        answer(
            "¿cuánto lleva el Logan de Lucía en el taller?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("6 días")
        ),
        answer(
            "¿qué citas tengo mañana?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            listOf("Carlos Ospina", "Lucía Ospina", "08:00", "15:00"),
            lacks = listOf("marta henao")
        ),
        answer(
            "¿cuántos días le quedan a la garantía de los amortiguadores del Picanto?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("125 días")
        ),
        answer(
            "si el cliente trae su propio repuesto, ¿qué garantía le doy?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("mano de obra", "30 días")
        ),
        answer(
            "¿cuántos meses de garantía tiene la caja de la Fortuner?",
            Kind.LONG_NOTE,
            listOf("search", "read", "links", "read", "answer"),
            listOf("12 meses")
        ),
        answer(
            "¿lubricantes antioquia va a subir los precios?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("diciembre")
        ),
        answer(
            "¿cómo está el compresor?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("válvula")
        ),
        answer(
            "¿cuál de los mecánicos tiene el salario base más alto?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "answer"),
            listOf("Wilson Cardona")
        ),
        answer(
            "pásame el teléfono de Jorge Arango",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("412 7781", "teléfono es")
        ),
        answer(
            "¿cuánto cuesta la certificación anual del elevador?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("cuesta 280", "cuesta $280", "cuesta $ 280")
        ),
        answer(
            "¿a qué hora llega el kit de embrague de la Frontier?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("llega a las")
        )
    )
}
