package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes to the Blind Taller notes that the words make clear. */
internal object BlindTallerChanges {
    val all = listOf(
        change(
            "en la orden del Logan agrega la tarea: llamar a Lucía cuando llegue el kit",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("OT-102", "llamar a Lucía")
        ),
        change(
            "Marta ya aprobó lo del Swift, ponle estado aprobada a la orden",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("OT-107", "aprobada")
        ),
        change(
            "ponle la etiqueta #credito a Transportes La Ladera",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Transportes La Ladera", "credito")
        ),
        change(
            "agrega al inventario de herramientas una pistola de " +
                "impacto neumática, 1, nueva, en el banco 2",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Inventario de herramientas", "pistola de impacto")
        ),
        change(
            "hazme una nota Resumen Lucía Ospina con sus " +
                "dos carros, sus órdenes y lo que debe",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "read", "write_note", "propose"),
            listOf("Resumen Lucía Ospina", "Renault Logan", "Kia Picanto", "FV-2211")
        ),
        change(
            "mueve la nota de Transportes La Ladera " +
                "a una carpeta nueva que se llame Empresas",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Transportes La Ladera", "Empresas")
        ),
        change(
            "cámbiale el nombre a la nómina por Nómina primera quincena noviembre",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Nómina primera quincena noviembre")
        ),
        change(
            "la cita de Jorge pásala para el 2026-11-20 a la misma hora",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Jorge Arango", "2026-11-20", "14:00")
        ),
        change(
            "ponle #debe a todos los clientes que tengan factura pendiente",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "propose"),
            listOf("Marta Henao", "Lucía Ospina", "debe"),
            lacks = listOf("carlos ospina", "jorge arango")
        ),
        change(
            "ya pagué la LA-0917, actualízala",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("LA-0917", "pagada")
        ),
        change(
            "crea la orden OT-108 para el Mazda de Carlos, cambio de aceite, entra mañana",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "write_note", "propose"),
            listOf("OT-108", "Carlos Ospina")
        ),
        change(
            "en las facturas de proveedores agrega la AL-5650 " +
                "de Autopartes Laureles por 290.000, vence 2026-12-09, pendiente",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Proveedores", "AL-5650", "290.000")
        )
    )
}
