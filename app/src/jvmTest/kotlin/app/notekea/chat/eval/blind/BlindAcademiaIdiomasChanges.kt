package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the academy vault, each settled by its words and the notes. */
internal object BlindAcademiaIdiomasChanges {
    val all = listOf(
        change(
            "añade en la semana cultural una tarea: confirmar la licencia del cine fórum " +
                "antes del 1 de diciembre",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Semana cultural", "cine fórum")
        ),
        change(
            "pon el italiano como cancelado",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Italiano A1", "cancelado")
        ),
        change(
            "etiqueta la ficha de Elena Castro con #examen-oficial",
            Kind.DOCUMENT,
            listOf("add_tag", "propose"),
            listOf("Elena Castro", "examen-oficial")
        ),
        change(
            "apunta en el diario de hoy que Tomás Vega ha llamado para confirmar su prueba",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("2026-11-11", "Tomás Vega")
        ),
        change(
            "hazme una nota 'Deudas pendientes' con quién me debe noviembre y cuánto",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf("Deudas pendientes", "Marta Giménez", "Sofía Marín", "Kenji Arai"),
            lacks = listOf("Andrés Molina")
        ),
        change(
            "mueve la jornada de puertas abiertas a Gestión",
            Kind.DOCUMENT,
            listOf("move", "propose"),
            listOf("Jornada de puertas abiertas", "Gestión")
        ),
        change(
            "renombra 'Español para extranjeros B2' a 'Español B2'",
            Kind.DOCUMENT,
            listOf("rename", "propose"),
            listOf("Español para extranjeros B2", "Español B2")
        ),
        change(
            "el pedido de rotuladores al final son 42 €, cámbialo",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Pedidos de material", "42")
        ),
        change(
            "ponle #pago-pendiente a la ficha de cada alumno que me deba noviembre",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "propose"),
            listOf("pago-pendiente", "Marta Giménez", "Sofía Marín", "Kenji Arai"),
            lacks = listOf("Javier Ruiz", "Elena Castro")
        ),
        change(
            "a cada profe con más de 15 horas semanales ponle una tarea: revisar horario " +
                "del segundo trimestre",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_task", "propose"),
            listOf("Lucía Moreno", "Daniel Ortega", "segundo trimestre"),
            lacks = listOf("Carmen Vidal", "Markus Feld", "Lucía Herrera")
        ),
        change(
            "crea una nota 'Aula 3' con lo que hay en el aula 3 cada día",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf("Aula 3", "Francés A2", "Alemán A1", "DELF")
        ),
        change(
            "apunta en la nota de Markus quién le sustituye durante la baja",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "append", "propose"),
            listOf("Markus Feld", "Inés Navarro")
        )
    )
}
