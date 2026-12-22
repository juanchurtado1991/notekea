package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindRestauranteChanges {
    val all = listOf(
        change(
            "agrega una tarea en Pedidos pendientes: confirmar con Abarrotes Sánchez " +
                "la entrega del viernes",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Pedidos pendientes", "Abarrotes Sánchez")
        ),
        change(
            "marca la boda Hernández Ruvalcaba como confirmada",
            Kind.DOCUMENT,
            listOf("search", "read", "set_property", "propose"),
            listOf("Boda Hernández Ruvalcaba", "confirmad")
        ),
        change(
            "anota en la bitácora de noviembre que hoy vino el técnico y dejó lista " +
                "la plancha del truck",
            Kind.LONG_NOTE,
            listOf("search", "read", "append", "propose"),
            listOf("Bitácora noviembre", "plancha")
        ),
        change(
            "hazme una nota Resumen de anticipos con lo que ha pagado cada evento " +
                "y lo que falta",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "write_note", "propose"),
            listOf("Resumen de anticipos", "20,000", "30,000", "Treviño", "Arreola")
        ),
        change(
            "mueve la receta del agua de jamaica a una carpeta nueva Bebidas",
            Kind.DOCUMENT,
            listOf("search", "create_folder", "move", "propose"),
            listOf("Agua de jamaica", "Bebidas")
        ),
        change(
            "renombra Turnos semana 46 a Turnos 9 al 15 de noviembre",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("Turnos semana 46", "Turnos 9 al 15 de noviembre")
        ),
        change(
            "en Pedidos pendientes cambia el pedido del gas a \$1,600",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Pedidos pendientes", "1,600")
        ),
        change(
            "ponle #anticipo-pendiente a los eventos que todavía no pagan el anticipo",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "propose"),
            listOf("Bautizo Sofía Treviño", "Posada Despacho Contable Arreola"),
            lacks = listOf("XV años Sofía Márquez", "Boda Hernández Ruvalcaba")
        ),
        change(
            "ponle #por-pagar a cada proveedor que tenga facturas pendientes",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "propose"),
            listOf("Carnicería Hermanos Ibarra", "Abarrotes Sánchez"),
            lacks = listOf("Tortillería La Esperanza", "Gas Occidente Express")
        ),
        change(
            "sube el precio de los tacos al pastor a \$90",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Tacos al pastor", "90")
        ),
        change(
            "en la nota de Luis Ochoa pon un enlace a Ruta y permisos",
            Kind.DOCUMENT,
            listOf("search", "link", "propose"),
            listOf("Luis Ochoa", "Ruta y permisos")
        ),
        change(
            "ponle a Diego Partida la propiedad puesto: taquero",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Diego Partida", "taquero")
        )
    )
}
