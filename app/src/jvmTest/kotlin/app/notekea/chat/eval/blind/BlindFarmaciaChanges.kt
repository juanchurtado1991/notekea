package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindFarmaciaChanges {
    val all = listOf(
        change(
            "en la nota de Droguería Pacífico Sur agrégame la tarea de llamar a Valentina " +
                "por la devolución del omeprazol",
            Kind.DOCUMENT,
            listOf("add_task", "propose"),
            listOf("Droguería Pacífico Sur", "Valentina")
        ),
        change(
            "en la nota de la inspección de la Seremi cambia el status a agendada",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Inspección", "agendada")
        ),
        change(
            "ponle el tag #pagar-noviembre a los proveedores a los que les debo " +
                "una factura que vence este mes",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "add_tag", "propose"),
            listOf("Droguería Pacífico Sur", "Laboratorio Austral Genéricos"),
            lacks = listOf("Droguería del Pacífico")
        ),
        change(
            "anota en Cadena de frío la temperatura de hoy en la mañana: 4,2, firma CR",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Cadena de frío", "4,2")
        ),
        change(
            "hazme una nota Resumen proveedores con el plazo de pago y el pedido mínimo " +
                "de cada proveedor",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "write_note", "propose"),
            listOf(
                "Resumen proveedores",
                "del Pacífico",
                "Pacífico Sur",
                "Austral",
                "45 días",
                "60 días",
                "200"
            )
        ),
        change(
            "crea una carpeta Archivo y mueve ahí Ventas septiembre 2026",
            Kind.DOCUMENT,
            listOf("create_folder", "move", "propose"),
            listOf("Ventas septiembre 2026", "Archivo")
        ),
        change(
            "renombra la nota del reglamento a Apuntes reglamento farmacias",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Apuntes reglamento farmacias")
        ),
        change(
            "el P-1192 se atrasa, cambia la llegada al 2026-11-20",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("P-1192", "2026-11-20")
        ),
        change(
            "en Stock general deja el salbutamol en 15 unidades",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Salbutamol", "15")
        ),
        change(
            "agrégale el tag #controlado a la nota de Camila Fuentes",
            Kind.DOCUMENT,
            listOf("add_tag", "propose"),
            listOf("Camila Fuentes", "controlado")
        ),
        change(
            "crea la nota de hoy en Bitácora: llegó un reclamo por demora en una receta",
            Kind.DOCUMENT,
            listOf("date", "write_note", "propose"),
            listOf("Bitácora", "reclamo")
        ),
        change(
            "en Laboratorio Austral Genéricos cambia el plazo de pago a 90 días",
            Kind.DOCUMENT,
            listOf("set_property", "propose"),
            listOf("Laboratorio Austral Genéricos", "90 días")
        )
    )
}
