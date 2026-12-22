package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

/** Changes the wine shop owner asks for; each is settled by her words and her notes. */
internal object BlindVinotecaChanges {
    val all = listOf(
        change(
            "agregá a pendientes del local: reclamar a Cerro Azul las botellas con corcho",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Pendientes del local", "corcho")
        ),
        change(
            "poné status agotado en la nota del Blend de Altura",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Blend de Altura 2019", "agotado")
        ),
        change(
            "poneles el tag #deuda a todas las bodegas " +
                "a las que les tengo una factura impaga",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("deuda", "Cerro Alto", "Vientos del Este", "Cerro Azul"),
            lacks = listOf("Las Tunas")
        ),
        change(
            "anotá en la nota de Vientos del Este " +
                "que el pedido 315 llegó con 2 botellas rotas",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("Vientos del Este", "rotas")
        ),
        change(
            "armame una nota 'Resumen club noviembre' con los socios activos, " +
                "su plan y cuántas botellas lleva cada uno",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "write_note", "propose"),
            listOf("Resumen club noviembre", "Paula Ibarra", "Nicolás Pardo"),
            lacks = listOf("Hernán Toledo")
        ),
        change(
            "mové la nota de la degustación de Torrontés a una carpeta Archivo dentro de " +
                "Degustaciones",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Degustación Torrontés 2026-08-22", "Archivo")
        ),
        change(
            "renombrá la nota de bajas y roturas a 'Roturas y bajas 2026'",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Roturas y bajas 2026")
        ),
        change(
            "en pedidos pendientes cambiá la entrega del pedido 312 al 2026-11-24",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Pedidos pendientes", "312")
        ),
        change(
            "a las notas de socios que tienen plan Reserva agregales el tag #reserva",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "propose"),
            listOf("Martín Gálvez", "Valeria Quiroga"),
            lacks = listOf("Lucía Bustos")
        ),
        change(
            "en la nota de Martín Gálvez poné plan: Gran Reserva",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Martín Gálvez", "Gran Reserva")
        ),
        change(
            "sumá una tarea en la agenda de degustaciones: " +
                "comprar copas para la de espumantes",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Agenda de degustaciones", "copas")
        ),
        change(
            "haceme una nota 'Deudas con bodegas' con las facturas que todavía no pagué",
            Kind.DOCUMENT,
            listOf("read", "write_note", "propose"),
            listOf("Deudas con bodegas", "1.020.000", "412.000", "290.000")
        )
    )
}
