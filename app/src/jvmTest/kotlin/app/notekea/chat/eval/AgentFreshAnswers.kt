package app.notekea.chat.eval

import app.notekea.chat.eval.AgentWideCase.End
import app.notekea.chat.eval.AgentWideCase.Kind

/** The questions of [AgentFreshCases], answered from the `Fresh Eval` notes or honestly not. */
internal object AgentFreshAnswers {
    private val READ = listOf("search", "read", "answer")
    private val OUTLINE = listOf("search", "outline", "read", "answer")
    private val BOTH = listOf("search", "read", "read", "answer")

    val all = listOf(
        AgentWideCase(
            "How much did the shop sell in November, not counting the refunded order?",
            Kind.LONG_NOTE,
            READ,
            End.ANSWER,
            computed = listOf("180"),
            lacks = listOf("216")
        ),
        AgentWideCase(
            "what did order #1045 come to with shipping?",
            Kind.SEVERAL_NOTES,
            BOTH,
            End.ANSWER,
            computed = listOf("33")
        ),
        AgentWideCase(
            "How much have I budgeted for the Algarve bike trip in total?",
            Kind.AMBIGUOUS,
            READ,
            End.ANSWER,
            computed = listOf("676"),
            lacks = listOf("950")
        ),
        AgentWideCase(
            "What's the total of the shop budget for 2027?",
            Kind.AMBIGUOUS,
            READ,
            End.ANSWER,
            computed = listOf("950"),
            lacks = listOf("676")
        ),
        AgentWideCase(
            "How big was the deposit I paid for the studio?",
            Kind.DOCUMENT,
            OUTLINE,
            End.ANSWER,
            listOf("840")
        ),
        AgentWideCase(
            "What does it cost to replace a lost key at the studio?",
            Kind.DOCUMENT,
            OUTLINE,
            End.ANSWER,
            listOf("35")
        ),
        AgentWideCase(
            "¿Con cuántos días de antelación tengo que avisar si no quiero renovar " +
                "el estudio?",
            Kind.DOCUMENT,
            OUTLINE,
            End.ANSWER,
            listOf("60")
        ),
        AgentWideCase(
            "By what date do I have to tell the landlord if I don't want to renew " +
                "the studio?",
            Kind.DOCUMENT,
            OUTLINE,
            End.ANSWER,
            computed = listOf("30"),
            lacks = listOf("31")
        ),
        AgentWideCase(
            "What did the studio cost me altogether in October, rent included?",
            Kind.SEVERAL_NOTES,
            BOTH,
            End.ANSWER,
            computed = listOf("492")
        ),
        AgentWideCase(
            "Which players still haven't handed in their medical form?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            listOf("Noa", "Sara", "Daniela"),
            lacks = listOf("Carla", "Alba", "Irene")
        ),
        AgentWideCase(
            "who's our top scorer so far and how many goals has she got",
            Kind.LONG_NOTE,
            READ,
            End.ANSWER,
            listOf("Irene"),
            listOf("4")
        ),
        AgentWideCase(
            "How many league points have we got this season?",
            Kind.LONG_NOTE,
            READ,
            End.ANSWER,
            computed = listOf("10")
        ),
        AgentWideCase(
            "What will the Christmas tournament registration cost the team?",
            Kind.SEVERAL_NOTES,
            BOTH,
            End.ANSWER,
            computed = listOf("180"),
            lacks = listOf("135")
        ),
        AgentWideCase(
            "How many days are left until the Christmas tournament?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            computed = listOf("38")
        ),
        AgentWideCase(
            "Above what temperature do we have to give the girls water breaks, " +
                "and how often?",
            Kind.DOCUMENT,
            OUTLINE,
            End.ANSWER,
            listOf("30", "15")
        ),
        AgentWideCase(
            "What's the sibling discount on the club fee?",
            Kind.DOCUMENT,
            OUTLINE,
            End.ANSWER,
            listOf("20")
        ),
        AgentWideCase(
            "What position does the assistant coach's daughter play?",
            Kind.SEVERAL_NOTES,
            BOTH,
            End.ANSWER,
            listOf("Aitana", "defen")
        ),
        AgentWideCase(
            "¿Cuántas pastillas toma papá al día?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            computed = listOf("5")
        ),
        AgentWideCase(
            "When is dad's next neurology appointment, and who with?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            listOf("Lamas", "10:30")
        ),
        AgentWideCase(
            "Is papá allergic to any medicine?",
            Kind.DOCUMENT,
            OUTLINE,
            End.ANSWER,
            listOf("penicil")
        ),
        AgentWideCase(
            "What should whoever is with dad do if he falls and hits his head?",
            Kind.DOCUMENT,
            OUTLINE,
            End.ANSWER,
            listOf("112")
        ),
        AgentWideCase(
            "¿Cuánto le debo a Lucía por las horas de octubre?",
            Kind.AMBIGUOUS,
            BOTH,
            End.ANSWER,
            computed = listOf("870"),
            lacks = listOf("990")
        ),
        AgentWideCase(
            "How much do I owe Marco for the lessons I haven't paid yet?",
            Kind.SEVERAL_NOTES,
            BOTH,
            End.ANSWER,
            computed = listOf("50")
        ),
        AgentWideCase(
            "¿Cómo se dice «grifo» en portugués según mis notas?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            listOf("torneira")
        ),
        AgentWideCase(
            "How much is the CIPLE exam fee?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            listOf("85")
        ),
        AgentWideCase(
            "How many kilos of tomatoes did I pick this year?",
            Kind.LONG_NOTE,
            READ,
            End.ANSWER,
            computed = listOf("13")
        ),
        AgentWideCase(
            "What was my longest bike ride this year?",
            Kind.LONG_NOTE,
            OUTLINE,
            End.ANSWER,
            listOf("Ronda", "112")
        ),
        AgentWideCase(
            "At what odometer reading did I get the bike chain replaced?",
            Kind.LONG_NOTE,
            OUTLINE,
            End.ANSWER,
            listOf("4820")
        ),
        AgentWideCase(
            "how many km did I ride in 2026 according to my bike log",
            Kind.LONG_NOTE,
            READ,
            End.ANSWER,
            computed = listOf("800")
        ),
        AgentWideCase(
            "How long is the Algarve route in km?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            computed = listOf("320")
        ),
        AgentWideCase(
            "What should I quote for a rush full-page illustration?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            computed = listOf("494")
        ),
        AgentWideCase(
            "How much money do clients still owe me?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "answer"),
            End.ANSWER,
            computed = listOf("2030"),
            lacks = listOf("2630")
        ),
        AgentWideCase(
            "Which client invoice is due soonest?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "answer"),
            End.ANSWER,
            listOf("Brisa")
        ),
        AgentWideCase(
            "Who prints my calendars, and what's their minimum order?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            listOf("Imprenta Sur", "20")
        ),
        AgentWideCase(
            "How much did Pedro Vidal pay me for the labels?",
            Kind.AMBIGUOUS,
            READ,
            End.ANSWER,
            listOf("600")
        ),
        AgentWideCase(
            "Which dinners on this week's menu are vegetarian?",
            Kind.SEVERAL_NOTES,
            listOf("search", "read", "read", "read", "answer"),
            End.ANSWER,
            listOf("Garbanzos con espinacas", "Tortilla", "Curry de garbanzos"),
            lacks = listOf("Hummus")
        ),
        AgentWideCase(
            "What does Lucía Ortega charge per hour?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            lacks = listOf("10 €", "€10", "10 euros", "10/h")
        ),
        AgentWideCase(
            "What was the November electricity bill at the studio?",
            Kind.SEVERAL_NOTES,
            READ,
            End.ANSWER,
            listOf("arriv")
        ),
        AgentWideCase(
            "How much did the train back from Ronda cost me?",
            Kind.LONG_NOTE,
            READ,
            End.ANSWER,
            lacks = listOf("38")
        )
    )
}
