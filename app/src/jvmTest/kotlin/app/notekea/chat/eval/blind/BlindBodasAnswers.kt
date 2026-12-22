package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindBodasAnswers {
    val all = listOf(
        answer(
            "cuántos invitados confirmados tiene la boda de Martina y Tomás?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("128")
        ),
        answer(
            "qué plato principal eligieron Sofía y Federico para su boda?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("ojo de bife"),
            lacks = listOf("lomo al malbec")
        ),
        answer(
            "cuántos días faltan para la boda de Martina y Tomás?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("24 días")
        ),
        answer(
            "cuántos días hay entre la degustación de Sofía y Federico y su boda?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            computed = listOf("108 días")
        ),
        answer(
            "según el contrato, cuánto cobro por cada hora extra el día de la boda?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("380.000"),
            lacks = listOf("85.000")
        ),
        answer(
            "Martina tiene alguna alergia que tenga que avisarle al catering?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("frutos secos")
        ),
        answer(
            "sumando la boda de Martina y la de Sofía, cuántos invitados confirmados tengo?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("189")
        ),
        answer(
            "cuál es el promedio de invitados en lista entre mis tres bodas?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            computed = listOf("155")
        ),
        answer(
            "qué catering me dio la mejor degustación, el de octubre o el de noviembre?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Almagro Sur")
        ),
        answer(
            "qué facturas tengo sin cobrar?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("F-0043", "F-0046", "F-0048"),
            lacks = listOf("F-0041", "F-0044")
        ),
        answer(
            "cuántas horas facturables le dediqué a la boda de Sofía y Federico en octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("18 horas")
        ),
        answer(
            "qué saldos de lo de Martina y Tomás vencen antes del 30 de noviembre?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Quinta Los Aromos", "Almagro Sur"),
            lacks = listOf("Ferreyra", "Benítez", "Dulce Abril")
        ),
        answer(
            "qué tema eligieron Sofía y Federico para el vals?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Luz de Diciembre")
        ),
        answer(
            "cuántos días pasaron desde que Camila y Diego firmaron el contrato conmigo?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("76 días")
        ),
        answer(
            "cuál es el CUIT de Catering Almagro Sur?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("30-71458823-6")
        ),
        answer(
            "cuánto pagaron Camila y Diego de seña a la Quinta Los Aromos?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("3.500.000")
        ),
        answer(
            "a qué hora llega el fotógrafo a la boda de Sofía y Federico?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("13:00")
        ),
        answer(
            "qué salón tenía problemas de estacionamiento?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("El Ombú Viejo")
        )
    )
}
