package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes proposed in the Blind Apicultor vault. */
internal object BlindApicultorChanges {
    val all = listOf(
        change(
            "añade en Reinas una tarea: marcar en azul la reina nueva de la L8",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Reinas", "L8")
        ),
        change(
            "marca el pedido de Marta Vílchez como enviado hoy",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Marta Vílchez", "enviado")
        ),
        change(
            "en Apiario Órgiva pon la propiedad colmenas a 7, que he hecho un enjambre",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Apiario Órgiva", "7")
        ),
        change(
            "pon la etiqueta #moroso a los clientes que tengan alguna factura sin pagar",
            Kind.SEVERAL_NOTES,
            listOf(
                "search",
                "read",
                "read",
                "read",
                "read",
                "add_tag",
                "add_tag",
                "propose"
            ),
            listOf("moroso", "La Alacena de Lola", "Herboristería Romero"),
            lacks = listOf("Hotel Cerro Azul", "Restaurante El Aljibe")
        ),
        change(
            "añade a Tratamientos varroa una fila: 2026-11-12, Lanjarón, timol, " +
                "2 colmenas, 18 €",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Tratamientos varroa", "timol")
        ),
        change(
            "hazme una nota Resumen cosecha con los kg totales de 2025 y de 2026",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "write_note", "propose"),
            listOf("Resumen cosecha"),
            listOf("367", "468")
        ),
        change(
            "mueve la Reunión 2026-10-20 a una carpeta Actas dentro de Cooperativa",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Reunión 2026-10-20", "Actas")
        ),
        change(
            "renombra Citas OCA a Citas oficina comarcal",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Citas oficina comarcal")
        ),
        change(
            "el mercado ecológico de Granada sube la cuota a 30 €, cámbialo en la nota",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Mercado ecológico de Granada", "30")
        ),
        change(
            "en Inspecciones noviembre añade una tarea de tratar cada colmena con más de " +
                "10 ácaros en el conteo",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("L3", "L6", "O4"),
            lacks = listOf("O5")
        ),
        change(
            "crea una nota Pedido Envases Alpujarra: 400 tarros de 250 g con tapa",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf("Envases Alpujarra", "400")
        ),
        change(
            "en Apiario Lanjarón, en la fila de la L3, pon que la reina es de " +
                "[[Paco Jiménez]]",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "edit_note", "propose"),
            listOf("Apiario Lanjarón", "Paco Jiménez"),
            lacks = listOf("Olmedo")
        )
    )
}
