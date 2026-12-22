package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCarpinteroChanges {
    val all = listOf(
        change(
            "pon la etiqueta #impago a todos los clientes que tengan alguna " +
                "factura pendiente",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "add_tag", "propose"),
            listOf("impago", "Iñaki Larrea", "Begoña Sáez", "Txoko Berria"),
            lacks = listOf("Amaia Uriarte", "Koldo Arrieta", "Iñaki Zubiaurre")
        ),
        change(
            "añade a la mesa de Zubiaurre una tarea: comprar cola de poliuretano",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Mesa comedor Zubiaurre", "cola de poliuretano")
        ),
        change(
            "pon el armario de Amaia en estado montaje",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Armario empotrado Uriarte", "montaje")
        ),
        change(
            "etiqueta con #urgente el encargo sin entregar que tenga la " +
                "entrega más cercana",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "add_tag", "propose"),
            listOf("Armario empotrado Uriarte", "urgente"),
            lacks = listOf("Banco jardín Arrieta")
        ),
        change(
            "añade al diario de ayer: Amaia confirma el montaje el día 27",
            Kind.DOCUMENT,
            listOf("date", "search", "read", "append", "propose"),
            listOf("2026-11-10", "montaje")
        ),
        change(
            "hazme una nota Entregas diciembre con los encargos que entrego " +
                "en diciembre y su fecha",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "write_note", "propose"),
            listOf("Entregas diciembre", "Zubiaurre", "Larrea", "Sáez"),
            lacks = listOf("Uriarte")
        ),
        change(
            "mueve Ideas de diseño a una carpeta nueva que se llame Ideas",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Ideas de diseño")
        ),
        change(
            "renombra Pedido maderas octubre a Pedido maderas 2026-10",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Pedido maderas 2026-10")
        ),
        change(
            "la ITV cámbiala a las 10:30",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("ITV", "10:30")
        ),
        change(
            "en la ficha de Begoña Sáez pon la propiedad telefono: 600 123 987",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Begoña Sáez", "600 123 987")
        ),
        change(
            "añade a las normas de seguridad, en lo de la tupí: " +
                "nunca usarla sin el protector",
            Kind.LONG_NOTE,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Normas de seguridad", "protector")
        ),
        change(
            "pon #nogal a todos los encargos que lleven nogal",
            Kind.SEVERAL_NOTES,
            listOf("list", "read", "read", "read", "add_tag", "propose"),
            listOf("Librería Larrea", "Barra Txoko Berria"),
            lacks = listOf(
                "Mesa comedor Zubiaurre",
                "Cuna Sáez",
                "Armario empotrado Uriarte"
            )
        )
    )
}
