package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Arquitecta notes, each settled by the words of the task and the notes. */
internal object BlindArquitectaChanges {
    val all = listOf(
        change(
            "agrega una tarea a Casa La Reina: revisar impermeabilización de la terraza " +
                "antes del 20 de noviembre",
            Kind.DOCUMENT,
            listOf("search", "add_task", "propose"),
            listOf("Casa La Reina", "impermeabilización")
        ),
        change(
            "cambia el status de Remodelación Providencia a cerrado",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Remodelación Providencia", "cerrado")
        ),
        change(
            "ponle el tag #urgente al permiso de Ñuñoa",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Permiso Ñuñoa", "urgente")
        ),
        change(
            "en la visita de ayer a Ñuñoa agrega que Pizarro confirmó el inicio de obra " +
                "para el 23 de noviembre",
            Kind.DOCUMENT,
            listOf("search", "append", "propose"),
            listOf("Visita Ñuñoa", "inicio de obra")
        ),
        change(
            "hazme una nota Resumen cobranza con las cuotas vencidas de todos los proyectos",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "write_note", "propose"),
            listOf(
                "Resumen cobranza",
                "Patricia Muñoz",
                "Ignacio Vera",
                "1.800.000",
                "4.140.000"
            )
        ),
        change(
            "mueve la cotización de estructura de Peñalolén a la carpeta Proyectos",
            Kind.DOCUMENT,
            listOf("search", "move", "propose"),
            listOf("Cotización estructura Peñalolén", "Proyectos")
        ),
        change(
            "renombra Agenda noviembre a Agenda noviembre 2026",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Agenda noviembre 2026")
        ),
        change(
            "marca como pagada la cuota 2 de Patricia",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Honorarios", "Cuota 2")
        ),
        change(
            "ponle el tag #moroso a las notas de los clientes que tienen alguna " +
                "cuota vencida",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "date", "add_tag", "add_tag", "propose"),
            listOf("Patricia Muñoz", "Ignacio Vera", "moroso"),
            lacks = listOf("Rodrigo Muñoz", "Daniela Soto")
        ),
        change(
            "pasa la reunión con Daniela a las 11:00",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Agenda noviembre", "11:00")
        ),
        change(
            "enlaza la visita del 4 de noviembre con la cotización de estructura",
            Kind.SEVERAL_NOTES,
            listOf("search", "search", "link", "propose"),
            listOf("Visita Peñalolén", "Cotización estructura Peñalolén")
        ),
        change(
            "crea una carpeta Archivo y mueve ahí Remodelación Providencia",
            Kind.DOCUMENT,
            listOf("create_folder", "move", "propose"),
            listOf("Archivo", "Remodelación Providencia")
        )
    )
}
