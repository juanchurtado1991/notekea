package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions for the bakery vault: facts, sums, dates, long notes and three it cannot answer. */
internal object BlindPanaderiaAnswers {
    val all = listOf(
        answer(
            "cuánto me deben en total por las facturas de noviembre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("1599"),
            lacks = listOf("1895")
        ),
        answer(
            "cuánto me debe Marleny Quispe?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("385"),
            lacks = listOf("681")
        ),
        answer(
            "cuánto ya me pagaron de las facturas de este mes?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("2268")
        ),
        answer(
            "a qué hora le dejamos el pan a Marleny?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("7:15")
        ),
        answer(
            "a cuánto está ahora el saco de harina?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("115")
        ),
        answer(
            "cuánto sumaron los pedidos de octubre, descontando la devolución?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("5770")
        ),
        answer(
            "cuántos días van desde el último mantenimiento del horno?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("84 días")
        ),
        answer(
            "cuántos días faltan para que vengan a ver la cámara de frío?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("9 días")
        ),
        answer(
            "a cuánto vendo el panetón al por mayor?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("24")
        ),
        answer(
            "a qué temperatura se hornea el panetón?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("165")
        ),
        answer(
            "cuánto le voy a cobrar a Marleny por sus panetones de navidad?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("1440")
        ),
        answer(
            "con cuánta anticipación me tienen que pedir vacaciones?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("20 días")
        ),
        answer(
            "cuánto fue la planilla de octubre sin contar el bono?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("6300")
        ),
        answer(
            "cuántos panes franceses hicimos entre el lunes 9 y el martes 10?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("3550")
        ),
        answer(
            "promedio diario de pan de tres puntas producido del 9 al 11 de noviembre?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("630")
        ),
        answer(
            "cuál es el RUC de Marleny Quispe?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("ruc de marleny quispe es 10294718365")
        ),
        answer(
            "cuánto me costó el arreglo de la amasadora?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("amasadora costó s/ 450", "amasadora costó 450")
        ),
        answer(
            "cuándo es el cumpleaños de Luis Apaza?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("luis apaza cumple el 27")
        )
    )
}
