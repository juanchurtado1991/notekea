package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindInmueblesAnswers {
    val all = listOf(
        answer(
            "cuánto paga Diego de alquiler?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("890")
        ),
        answer(
            "de quién es el piso de Arganzuela 3?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            listOf("Rosa Puig")
        ),
        answer(
            "quién administra la comunidad de Delicias 40?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            listOf("Elena Robles")
        ),
        answer(
            "en el contrato tipo, hasta cuánto pagan los inquilinos de reparaciones?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("150")
        ),
        answer(
            "los inquilinos pueden tener perro? qué pone el contrato tipo",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("15 kg")
        ),
        answer(
            "Fuencarral 88 tiene trastero?",
            Kind.LONG_NOTE,
            listOf("search", "read", "answer"),
            listOf("T-7")
        ),
        answer(
            "cuánto han pagado los propietarios en reparaciones este año?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("935"),
            lacks = listOf("1710")
        ),
        answer(
            "cuánto suman al mes las cuotas de comunidad de todos los pisos?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("544")
        ),
        answer(
            "cuánto dinero cobré con retraso en septiembre y octubre, y de qué pisos?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            listOf("Delicias 40", "Ercilla 22"),
            listOf("2810")
        ),
        answer(
            "con cuántos días de antelación me avisó Paula de que se va?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("74 días")
        ),
        answer(
            "cuántos días le quedan al contrato de Samuel?",
            Kind.DOCUMENT,
            listOf("search", "read", "date", "answer"),
            computed = listOf("354")
        ),
        answer(
            "qué propietario me deja más honorarios al mes?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "calculate", "answer"),
            listOf("Rosa Puig", "170")
        ),
        answer(
            "cuánto pagará Rosa en 2027 por Arganzuela 3 sumando comunidad y derrama?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "calculate", "answer"),
            computed = listOf("1908")
        ),
        answer(
            "cuántas visitas tengo esta semana y con quién?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "date", "answer"),
            listOf("Hugo Marín", "Adriana Coll", "Sofía Llorente"),
            lacks = listOf("Bruno Esteve", "Martín Quiroga")
        ),
        answer(
            "cuánto le tengo que transferir a Andrés de la liquidación de octubre?",
            Kind.DOCUMENT,
            listOf("search", "read", "calculate", "answer"),
            computed = listOf("805")
        ),
        answer(
            "cuál es el teléfono de Irene Castaño?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("611 482 907")
        ),
        answer(
            "cuánto me cobró el pintor por pintar Jaén 9?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "answer"),
            lacks = listOf("540")
        ),
        answer(
            "en qué año compró Rosa el piso de Delicias 40?",
            Kind.DOCUMENT,
            listOf("search", "read", "answer"),
            lacks = listOf("compró en 2022", "comprado en 2022", "compró el piso en 2022")
        )
    )
}
