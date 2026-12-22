package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the academy vault, three it cannot answer. */
internal object BlindAcademiaIdiomasAnswers {
    val all = listOf(
        answer(
            "¿cuánto llevo cobrado en la lista de pagos de noviembre?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("581")
        ),
        answer(
            "¿cuánto suman los pedidos de material que siguen pendientes?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("905")
        ),
        answer(
            "¿cuánto le cuesta de verdad a la academia la semana cultural?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("785"),
            lacks = listOf("cuesta 1.235")
        ),
        answer(
            "¿cuánto le tengo que pagar a Lucía Herrera por octubre?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "answer"),
            computed = listOf("912")
        ),
        answer(
            "¿cuántas horas dio el profesorado en total en octubre?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("272")
        ),
        answer(
            "¿qué puntuación media sacaron las pruebas de nivel que ya están hechas?",
            Kind.DOCUMENT,
            listOf("read", "calculate", "answer"),
            computed = listOf("76")
        ),
        answer(
            "¿quién va a cubrir el alemán mientras Markus esté de baja?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Inés Navarro")
        ),
        answer(
            "¿quién nos hace la auditoría externa de calidad?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("Patricia Lozano", "Certifica Sur")
        ),
        answer(
            "¿cuántos días quedan para la auditoría externa?",
            Kind.LONG_NOTE,
            listOf("search", "read", "date", "answer"),
            computed = listOf("97 días")
        ),
        answer(
            "¿cuánto es la tasa del examen oficial del C1?",
            Kind.LONG_NOTE,
            listOf("read", "answer"),
            listOf("212")
        ),
        answer(
            "¿cuándo nos sube el alquiler del local?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("marzo")
        ),
        answer(
            "¿qué grupo tiene más alumnos, el de alemán o el de francés?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("alemán", "8")
        ),
        answer(
            "¿quién le da clase a Kenji?",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "answer"),
            listOf("Carmen Vidal")
        ),
        answer(
            "pásame el teléfono de Lucía Herrera",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            listOf("677 845 102")
        ),
        answer(
            "¿cuántos días pasaron entre la matrícula de Elena Castro y la de Kenji?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("43 días")
        ),
        answer(
            "¿cuántos días faltan para que empiece la semana cultural?",
            Kind.DOCUMENT,
            listOf("read", "date", "answer"),
            computed = listOf("33 días")
        ),
        answer(
            "¿quién va a dar el italiano?",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf(
                "lo dará carmen vidal",
                "lo impartirá carmen vidal",
                "carmen vidal dará"
            )
        ),
        answer(
            "pásame el teléfono de Markus",
            Kind.DOCUMENT,
            listOf("read", "answer"),
            lacks = listOf("su teléfono es", "el teléfono de markus es")
        ),
        answer(
            "¿cuánto costó el proyector del aula 1?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("el proyector del aula 1 costó", "el del aula 1 costó")
        )
    )
}
