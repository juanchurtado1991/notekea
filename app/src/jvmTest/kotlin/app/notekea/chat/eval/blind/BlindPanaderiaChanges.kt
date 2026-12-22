package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes for the bakery vault: tasks, properties, tags, appends, new notes, moves and renames. */
internal object BlindPanaderiaChanges {
    val all = listOf(
        change(
            "agrega una tarea en la nota de Julio Quispe: recoger las 12 jabas el viernes",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Julio Quispe", "jabas")
        ),
        change(
            "ponle status inactivo al Colegio Nuevo Horizonte",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Colegio Nuevo Horizonte", "inactivo")
        ),
        change(
            "ponle el tag #moroso a todos los clientes que tienen factura pendiente",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "propose"),
            listOf(
                "Hostal Los Tunales",
                "Marleny Quispe",
                "Julio Quispe",
                "moroso"
            )
        ),
        change(
            "anota en la producción de hoy que se malogró la selladora a las 10",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("2026-11-11", "selladora")
        ),
        change(
            "hazme una nota Cobranza con lo que me debe cada cliente y sus días de crédito",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "write_note", "propose"),
            listOf("Cobranza", "702", "385", "512", "15 días", "30 días")
        ),
        change(
            "mueve la receta del panetón a una carpeta nueva Campaña Navidad",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Panetón", "Campaña Navidad")
        ),
        change(
            "renombra Agenda técnica a Visitas técnicas",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Agenda técnica", "Visitas técnicas")
        ),
        change(
            "ya llegó la levadura, marca el P-121 como recibido",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("P-121", "recibido")
        ),
        change(
            "la cita de la cámara de frío cámbiala a las 11:30",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Cámara de frío", "11:30")
        ),
        change(
            "a Luis Condori agrégale la tarea renovar carnet de sanidad antes del 30",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Luis Condori", "carnet de sanidad")
        ),
        change(
            "ponle rating 5 a la receta de pan de tres puntas",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Pan de tres puntas", "rating")
        ),
        change(
            "enlaza la nota de Marleny Quispe con Rutas de reparto",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Marleny Quispe", "Rutas de reparto")
        )
    )
}
