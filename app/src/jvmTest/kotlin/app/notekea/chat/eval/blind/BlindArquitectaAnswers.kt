package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Questions answered from the Blind Arquitecta notes, three of them not answered by any note. */
internal object BlindArquitectaAnswers {
    val all = listOf(
        answer(
            "cuál es el número del permiso de la casa la reina?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("PE-2026-0418")
        ),
        answer(
            "qué porcentaje del honorario de La Reina ya me pagaron?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("60")
        ),
        answer(
            "cuántos m2 suman mis cuatro proyectos?",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "calculate", "answer"),
            computed = listOf("471")
        ),
        answer(
            "cuál cotización de ventanas de La Reina sale más barata con la instalación " +
                "incluida?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            listOf("Termopanel Sur", "6.210.000"),
            lacks = listOf("la más barata es aluminios")
        ),
        answer(
            "cuántos días pasaron entre que ingresé el permiso de Ñuñoa y el acta de " +
                "observaciones?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("38 días")
        ),
        answer(
            "según mis apuntes de la ordenanza, qué vidrio tiene que llevar una baranda " +
                "de vidrio?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("laminado")
        ),
        answer(
            "de qué madera va a ser el deck de la terraza de Rodrigo?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("lenga")
        ),
        answer(
            "quién hace el cálculo estructural de Peñalolén?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "links", "read", "answer"),
            listOf("Marcela Oyarce")
        ),
        answer(
            "cuánto me debe Patricia de la cuota vencida?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("1.800.000")
        ),
        answer(
            "cuánto duraron en promedio las reuniones con clientes que ya tuve este mes?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("70")
        ),
        answer(
            "qué proyecto me paga más honorario por m2?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            listOf("Ñuñoa")
        ),
        answer(
            "cuántos días faltan para que venza la cuota 4 de La Reina?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("19 días")
        ),
        answer(
            "cuántas horas facturables le hice a Peñalolén en octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("35")
        ),
        answer(
            "cuántos días se demoró la DOM en aprobar el permiso de La Reina desde el " +
                "ingreso?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("106 días")
        ),
        answer(
            "de qué color quiere Patricia la fachada?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("gris perla")
        ),
        answer(
            "cuál es el teléfono de Jorge Salinas?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("el teléfono de jorge salinas es")
        ),
        answer(
            "cuánto costó al final la obra de Providencia?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("costó $31.400.000", "el costo final fue")
        ),
        answer(
            "cuántos m2 tiene el terreno de Peñalolén?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("el terreno tiene 142")
        )
    )
}
