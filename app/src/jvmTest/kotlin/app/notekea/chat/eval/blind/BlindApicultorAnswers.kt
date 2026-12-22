package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Apicultor vault, three of them not answered by the notes. */
internal object BlindApicultorAnswers {
    val all = listOf(
        answer(
            "cuánto me he gastado este año en varroa en el apiario de Órgiva?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("117"),
            lacks = listOf("269")
        ),
        answer(
            "cuántos días pasaron entre el amitraz y el sublimado de Lanjarón?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("55 días")
        ),
        answer(
            "cuántos kg de miel envasé este año?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("462")
        ),
        answer(
            "cuántos kilos de castaño extraje este año más que en 2025?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("49")
        ),
        answer(
            "quién me dio la reina nueva de la L3?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Paco Jiménez"),
            lacks = listOf("Olmedo")
        ),
        answer(
            "cuánto vendí el sábado en el mercado de Órgiva, quitando la devolución?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("348")
        ),
        answer(
            "cuál fue la media de ventas por mercado en octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("377"),
            lacks = listOf("301")
        ),
        answer(
            "cuánto suman los pedidos online pendientes de envío que ya están pagados?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("102")
        ),
        answer(
            "cuánto me deben las tiendas y restaurantes en facturas sin cobrar?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "calculate", "answer"),
            computed = listOf("281")
        ),
        answer(
            "a qué distancia mínima de una casa puedo tener colmenas?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("400")
        ),
        answer(
            "cuántos días me quedan hasta el último día para presentar la " +
                "declaración censal?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("50 días")
        ),
        answer(
            "cuánto pago de alquiler por el terreno del apiario de Órgiva?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("60")
        ),
        answer(
            "necesito 500 tarros de 1 kg con tapa: con qué proveedor me salen más " +
                "baratos y cuánto pagaría en total?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("Vidrios del Sur"),
            listOf("370"),
            listOf("345")
        ),
        answer(
            "qué teléfono tiene Inés Quesada?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("617", "659")
        ),
        answer(
            "cuántas colmenas tiene Paco Olmedo?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("40")
        ),
        answer(
            "cuándo me caduca el seguro de responsabilidad civil?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("2027-03-15")
        ),
        answer(
            "quién es ahora el tesorero de la cooperativa?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Rocío Aranda")
        ),
        answer(
            "cuántos días lleva huérfana la L8?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("18 días")
        )
    )
}
