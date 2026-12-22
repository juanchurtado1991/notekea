package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindCooperativaChanges {
    val all = listOf(
        change(
            "agrega a mis pendientes de la semana: comprar costales para el maíz",
            Kind.DOCUMENT,
            listOf("search", "read", "add_task", "propose"),
            listOf("Pendientes de la semana", "costales")
        ),
        change(
            "marca como pagado lo de Teodora en los pagos pendientes",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Pendientes", "Teodora")
        ),
        change(
            "ponle status firmado al contrato de maíz",
            Kind.DOCUMENT,
            listOf("search", "set_property", "propose"),
            listOf("Contrato de maíz", "firmado")
        ),
        change(
            "etiqueta con #adeudo a todos los socios a los que les debemos un pago",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "add_tag", "add_tag", "add_tag", "propose"),
            listOf("adeudo", "Aurelio", "Teodora", "Rosa Méndez"),
            lacks = listOf("Bartolo García")
        ),
        change(
            "haz una nota Adeudos a socios con lo que le debemos a cada uno, ya con " +
                "los anticipos descontados",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "write_note", "propose"),
            listOf("Adeudos a socios", "7,260", "9,460", "4,320"),
            listOf("11175")
        ),
        change(
            "crea una carpeta Contratos y mete ahí los dos contratos",
            Kind.SEVERAL_NOTES,
            listOf("search", "create_folder", "move", "move", "propose"),
            listOf("Contratos", "Contrato de agave 2026-2027", "Contrato de maíz")
        ),
        change(
            "renombra la nota del 2026-11-06 a 2026-11-06 visita a Teodora",
            Kind.DOCUMENT,
            listOf("search", "rename", "propose"),
            listOf("visita a Teodora")
        ),
        change(
            "cambia la cita con la tortillería a las 17:00",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("17:00", "Citas con compradores")
        ),
        change(
            "anota la carga de diésel de hoy: 40 litros, 990 pesos, km 185120, Aurelio",
            Kind.DOCUMENT,
            listOf("search", "read", "append", "propose"),
            listOf("Bitácora de combustible", "990", "185120")
        ),
        change(
            "ponle la etiqueta #jima a doña Rosa Hernández",
            Kind.DOCUMENT,
            listOf("search", "add_tag", "propose"),
            listOf("Rosa Hernández", "jima"),
            lacks = listOf("Rosa Méndez.md")
        ),
        change(
            "en el padrón pon que Bartolo ya completó su aportación",
            Kind.DOCUMENT,
            listOf("search", "read", "edit_note", "propose"),
            listOf("Padrón de socios", "Bartolo", "completa")
        ),
        change(
            "haz la nota de la asamblea del 6 de diciembre con el orden del día que " +
                "quedó en el acta de octubre",
            Kind.DOCUMENT,
            listOf("search", "read", "write_note", "propose"),
            listOf("suplente", "2027")
        )
    )
}
