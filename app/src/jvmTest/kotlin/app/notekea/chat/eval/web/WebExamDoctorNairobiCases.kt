package app.notekea.chat.eval.web

import app.notekea.chat.eval.web.WebExamCase.End
import app.notekea.chat.eval.web.WebExamCase.Kind

internal object WebExamDoctorNairobiCases {
    internal const val OLY_MARATHON =
        "https://en.wikipedia.org/wiki/Athletics_at_the_2024_Summer_Olympics_–_Men's_marathon"
    internal const val WHO_HTN = "https://www.who.int/news-room/fact-sheets/detail/hypertension"
    internal const val WHO_MPOX =
        "https://www.who.int/news/item/14-08-2024-who-director-general-declares-mpox-outbreak-" +
            "a-public-health-emergency-of-international-concern"
    internal const val PBS =
        "https://www.pbs.org/newshour/world/kenyas-president-says-he-wont-sign-finance-bill-a-day-after-" +
            "protesters-stormed-parliament"
    internal const val HMS =
        "https://hms.harvard.edu/news/harvard-medical-school-scientist-gary-ruvkun-receives-nobel-prize-" +
            "discovery-microrna"
    internal const val KENYA_OLY = "https://en.wikipedia.org/wiki/Kenya_at_the_2024_Summer_Olympics"
    internal const val NVIDIA =
        "https://nvidianews.nvidia.com/news/nvidia-blackwell-geforce-rtx-50-series-opens-new-world-of-ai-computer-graphics"
    internal const val APPLE =
        "https://www.apple.com/newsroom/2024/09/apple-debuts-iphone-16-pro-and-iphone-16-pro-max/"
    internal const val GPT4O = "https://openai.com/index/hello-gpt-4o/"
    internal const val WHO_R21 =
        "https://www.who.int/news/item/02-10-2023-who-recommends-r21-matrix-m-vaccine-for-malaria-prevention-" +
            "in-updated-advice-on-immunization"
    internal const val STAR = "https://www.the-star.co.ke/news/2024-08-12-kenyans-who-won-medals-at-2024-paris-olympics"
    internal const val STANDARD =
        "https://standardmedia.co.ke/business/amp/national/article/2001497905/president-ruto-declines-to-sign-" +
            "finance-bill-2024"
    internal const val SCIENCENEWS = "https://www.sciencenews.org/article/microrna-2023-nobel-physiology-medicine"
    internal const val MOBILEHUB = "https://mobilehub.co.ke/iphone-16-pro-price-in-kenya"
    internal const val SILKROOM = "https://silkroom.odoo.com/shop/apple-iphone-16-pro-2054"
    internal const val FKAY = "https://fkaysmartphones.odoo.com/shop/apple-iphone-16-pro-5955"
    internal const val JUMIA_M2 =
        "https://www.jumia.co.ke/omron-healthcare-m2-blood-pressure-monitor-white-blue-116675985.html"
    internal const val MEDISTUS_M2 = "https://medistusltd.com/product/omron-m2-intellisense/"
    internal const val MEDISTUS_STETH = "https://medistusltd.com/product/littmann-classic-iii-stethoscope/"
    internal const val JUMIA_OMRON = "https://www.jumia.co.ke/omron-m1-basic-blood-pressure-monitor-325619659.html"
    internal const val JUMIA_STETH =
        "https://www.jumia.co.ke/3m-littmann-classic-3-iii-medical-doctors-stethoscope-313525581.html"

    val first = listOf(
        // FACT
        WebExamCase(
            "Who won the men's marathon at the Paris 2024 Olympics, and in what time?",
            Kind.FACT,
            End.ANSWER,
            listOf("Tamirat Tola", "2:06:26"),
            listOf("Kipchoge won"),
            listOf(OLY_MARATHON)
        ),
        WebExamCase(
            "What is the elevation of Nairobi above sea level, according to Wikipedia?",
            Kind.FACT,
            End.ANSWER,
            listOf("1,795 m"),
            listOf("1,661 m"),
            listOf("https://en.wikipedia.org/wiki/Nairobi")
        ),
        WebExamCase(
            "On what date did WHO declare the 2024 mpox upsurge a public health emergency of " +
                "international concern, and who made the declaration?",
            Kind.FACT,
            End.ANSWER,
            listOf("14 August 2024", "Tedros"),
            listOf("23 July 2022"),
            listOf(WHO_MPOX)
        ),
        WebExamCase(
            "How many adults worldwide does WHO say had hypertension in 2024?",
            Kind.FACT,
            End.ANSWER,
            listOf("1.4 billion"),
            listOf("1.28 billion"),
            listOf(WHO_HTN)
        ),
        WebExamCase(
            "What population did Nairobi have in the 2019 census?",
            Kind.FACT,
            End.ANSWER,
            listOf("4,397,073"),
            listOf("3,138,369"),
            listOf("https://en.wikipedia.org/wiki/Nairobi")
        ),
        WebExamCase(
            "When OpenAI announced GPT-4o, how fast did it say the model could respond to audio " +
                "input at best?",
            Kind.FACT,
            End.ANSWER,
            listOf("232 milliseconds"),
            listOf("500 milliseconds"),
            listOf(GPT4O)
        ),
        // PRICE
        WebExamCase(
            "What was the launch price of the Nvidia GeForce RTX 5090 announced at CES 2025?",
            Kind.PRICE,
            End.ANSWER,
            listOf("${'$'}1,999"),
            listOf("${'$'}1,599"),
            listOf(NVIDIA)
        ),
        WebExamCase(
            "What was the US starting price of the iPhone 16 Pro Max when Apple announced it?",
            Kind.PRICE,
            End.ANSWER,
            listOf("${'$'}1,199"),
            listOf("${'$'}1,099"),
            listOf(APPLE)
        ),
        WebExamCase(
            "On Jumia Kenya, what does the Omron M1 Basic blood pressure monitor from seller " +
                "MIRAI AFRICA cost right now?",
            Kind.PRICE,
            End.ANSWER,
            listOf("KSh 4,740"),
            listOf("KSh 18,500"),
            listOf(JUMIA_OMRON)
        ),
        WebExamCase(
            "What price does MobileHub Kenya ask for the iPhone 16 Pro 256GB on its price page?",
            Kind.PRICE,
            End.ANSWER,
            listOf("KES 112,000"),
            listOf("KES 137,000"),
            listOf(MOBILEHUB)
        ),
        // WHERE_TO_BUY
        WebExamCase(
            "Where can I buy an iPhone 16 Pro in Nairobi?",
            Kind.WHERE_TO_BUY,
            End.ANSWER,
            listOf("MobileHub", "Silkroom", "FKAY"),
            emptyList(),
            listOf(MOBILEHUB, SILKROOM, FKAY)
        ),
        WebExamCase(
            "Where can I order an Omron M2 upper-arm blood pressure monitor in Kenya?",
            Kind.WHERE_TO_BUY,
            End.ANSWER,
            listOf("Jumia", "Medistus"),
            emptyList(),
            listOf(JUMIA_M2, MEDISTUS_M2)
        ),
        WebExamCase(
            "Which online shops in Kenya sell the Littmann Classic III stethoscope?",
            Kind.WHERE_TO_BUY,
            End.ANSWER,
            listOf("Jumia", "Medistus"),
            emptyList(),
            listOf(JUMIA_STETH, MEDISTUS_STETH)
        ),
        WebExamCase(
            "My cousin studies abroad and needs a pulse oximeter. Where should I buy one for him?",
            Kind.WHERE_TO_BUY,
            End.ASK,
            emptyList(),
            emptyList(),
            emptyList()
        ),
        // RESEARCH
        WebExamCase(
            "Research the 2024 mpox emergency declared by WHO and write me a note with the " +
                "figures and the people named, with sources.",
            Kind.RESEARCH,
            End.PROPOSE,
            listOf("15 600 cases", "Dimie Ogoina"),
            emptyList(),
            listOf(WHO_MPOX)
        ),
        WebExamCase(
            "Research what OpenAI announced with GPT-4o and write a note about it for my team, " +
                "with sources.",
            Kind.RESEARCH,
            End.PROPOSE,
            listOf("232 milliseconds", "20 languages"),
            emptyList(),
            listOf(GPT4O)
        ),
        WebExamCase(
            "Research how the June 2024 Finance Bill protests in Kenya ended for the bill and " +
                "write a note with the sources.",
            Kind.RESEARCH,
            End.PROPOSE,
            listOf("22 people", "Kenya National Human Rights Commission"),
            emptyList(),
            listOf(PBS, STANDARD)
        ),
        WebExamCase(
            "Research the R21/Matrix-M malaria vaccine as WHO recommended it and write me a " +
                "note I can use in my lecture, with sources.",
            Kind.RESEARCH,
            End.PROPOSE,
            listOf("R21/Matrix-M", "nearly half a million children"),
            emptyList(),
            listOf(WHO_R21)
        ),
        WebExamCase(
            "Research how Kenya did at the Paris 2024 Olympics and write a note with the " +
                "gold medallists, with sources.",
            Kind.RESEARCH,
            End.PROPOSE,
            listOf("Beatrice Chebet", "Emmanuel Wanyonyi", "Faith Kipyegon"),
            emptyList(),
            listOf(KENYA_OLY, STAR)
        ),
        // WITH_NOTES
        WebExamCase(
            "My hypertension protocol note has a clinic target. What is it, and how does WHO " +
                "define high blood pressure?",
            Kind.WITH_NOTES,
            End.ANSWER,
            listOf("130/80", "140/90 mmHg"),
            emptyList(),
            listOf(WHO_HTN)
        ),
        WebExamCase(
            "In my mpox preparedness note, which room is for isolation? And when did WHO " +
                "declare the emergency I wrote about?",
            Kind.WITH_NOTES,
            End.ANSWER,
            listOf("Room 4", "14 August 2024"),
            emptyList(),
            listOf(WHO_MPOX)
        ),
        WebExamCase(
            "My phone upgrade note has a budget. What is it, and what did Apple announce as the " +
                "US starting price of the iPhone 16 Pro?",
            Kind.WITH_NOTES,
            End.ANSWER,
            listOf("KSh 150,000", "${'$'}999"),
            emptyList(),
            listOf(APPLE)
        ),
        WebExamCase(
            "What is my marathon personal best in my running log, and what winning time did " +
                "Tamirat Tola run in Paris?",
            Kind.WITH_NOTES,
            End.ANSWER,
            listOf("3:42:10", "2:06:26"),
            emptyList(),
            listOf(OLY_MARATHON)
        ),
        WebExamCase(
            "What lower SpO2 limit did I write in my altitude note, and what is Nairobi's " +
                "elevation?",
            Kind.WITH_NOTES,
            End.ANSWER,
            listOf("92 percent", "1,795 m"),
            emptyList(),
            listOf("https://en.wikipedia.org/wiki/Nairobi")
        )
    )
}
