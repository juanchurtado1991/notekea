package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindAbogadoAnswers {
    val all = listOf(
        answer(
            "cuánto me deben en total de facturas pendientes?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("54000"),
            lacks = listOf("63500")
        ),
        answer(
            "cuánto gasté en el despacho en octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("19589"),
            lacks = listOf("24489", "21939", "26839")
        ),
        answer(
            "cuántos días pasaron entre que corrieron a Mario y que presentamos la demanda?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("39 días"),
            lacks = listOf("32 días")
        ),
        answer(
            "qué interés moratorio trae mi carta de encargo?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("1.5"),
            lacks = listOf("3 %")
        ),
        answer(
            "con cuánto mínimo puedo cerrar convenio con el ferretero sin preguntarle " +
                "a Beatriz?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("350000")
        ),
        answer(
            "cuál es la última oferta de la empresa en lo de Mario?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("120000")
        ),
        answer(
            "quién es ahora el abogado del ferretero en lo de Arista?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Mónica Esparza")
        ),
        answer(
            "cuántos días faltan para la audiencia preliminar de Mario?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("8 días")
        ),
        answer(
            "cuánto pago al año de suscripciones con los precios de ahorita?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("16416")
        ),
        answer(
            "qué diferencia hay entre la pensión que pide Lucía y la que ofrece Óscar?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("4200"),
            lacks = listOf("2200")
        ),
        answer(
            "cuántos días me quedan para que se venza el contrato de renta de la oficina?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("140 días")
        ),
        answer(
            "qué testigo ofrecí en el caso de Mario?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Rubén Salinas")
        ),
        answer(
            "cuánto gasto en promedio al mes de papelería? toma octubre y noviembre",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("1400")
        ),
        answer(
            "qué cliente me ha pagado más este año?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            listOf("Constructora Arista")
        ),
        answer(
            "qué audiencias tengo la semana del 23 al 27 de noviembre?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "answer"),
            listOf("Lucía Fernández", "Héctor Galindo"),
            lacks = listOf("preliminar")
        ),
        answer(
            "cuál es el número de expediente de Patricia Ibarra?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("FAM-2290", "JL-1187", "CIV-1563")
        ),
        answer(
            "pásame la cédula profesional de Jorge Villarreal",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("8823415")
        ),
        answer(
            "cuánto me va a subir la renta de la oficina el año que entra?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("8%")
        )
    )
}
