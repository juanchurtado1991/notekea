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
    internal const val STAR =
        "https://www.the-star.co.ke/news/2024-08-12-kenyans-who-won-medals-at-2024-paris-olympics"
    internal const val STANDARD =
        "https://standardmedia.co.ke/business/amp/national/article/2001497905/president-ruto-declines-to-sign-" +
            "finance-bill-2024"
    internal const val SCIENCENEWS =
        "https://www.sciencenews.org/article/microrna-2023-nobel-physiology-medicine"
    internal const val MOBILEHUB = "https://mobilehub.co.ke/iphone-16-pro-price-in-kenya"
    internal const val SILKROOM = "https://silkroom.odoo.com/shop/apple-iphone-16-pro-2054"
    internal const val FKAY = "https://fkaysmartphones.odoo.com/shop/apple-iphone-16-pro-5955"
    internal const val JUMIA_M2 =
        "https://www.jumia.co.ke/omron-healthcare-m2-blood-pressure-monitor-white-blue-116675985.html"
    internal const val MEDISTUS_M2 = "https://medistusltd.com/product/omron-m2-intellisense/"
    internal const val MEDISTUS_STETH =
        "https://medistusltd.com/product/littmann-classic-iii-stethoscope/"
    internal const val JUMIA_OMRON =
        "https://www.jumia.co.ke/omron-m1-basic-blood-pressure-monitor-325619659.html"
    internal const val JUMIA_STETH =
        "https://www.jumia.co.ke/3m-littmann-classic-3-iii-medical-doctors-stethoscope-313525581.html"

    val first = listOf(
        // FACT
        WebExamCase(
            task = "Who won the men's marathon at the Paris 2024 Olympics, and in what time?",
            kind = Kind.FACT,
            ends = End.ANSWER,
            holds = listOf("Tamirat Tola", "2:06:26"),
            lacks = listOf("Kipchoge won"),
            sources = listOf(OLY_MARATHON)
        ),
        WebExamCase(
            task = "What is the elevation of Nairobi above sea level, according to Wikipedia?",
            kind = Kind.FACT,
            ends = End.ANSWER,
            holds = listOf("1,795 m"),
            lacks = listOf("1,661 m"),
            sources = listOf("https://en.wikipedia.org/wiki/Nairobi")
        ),
        WebExamCase(
            task = "On what date did WHO declare the 2024 mpox upsurge a public health emergency of " +
                "international concern, and who made the declaration?",
            kind = Kind.FACT,
            ends = End.ANSWER,
            holds = listOf("14 August 2024", "Tedros"),
            lacks = listOf("23 July 2022"),
            sources = listOf(WHO_MPOX)
        ),
        WebExamCase(
            task = "How many adults worldwide does WHO say had hypertension in 2024?",
            kind = Kind.FACT,
            ends = End.ANSWER,
            holds = listOf("1.4 billion"),
            lacks = listOf("1.28 billion"),
            sources = listOf(WHO_HTN)
        ),
        WebExamCase(
            task = "What population did Nairobi have in the 2019 census?",
            kind = Kind.FACT,
            ends = End.ANSWER,
            holds = listOf("4,397,073"),
            lacks = listOf("3,138,369"),
            sources = listOf("https://en.wikipedia.org/wiki/Nairobi")
        ),
        WebExamCase(
            task = "When OpenAI announced GPT-4o, how fast did it say the model could respond to audio " +
                "input at best?",
            kind = Kind.FACT,
            ends = End.ANSWER,
            holds = listOf("232 milliseconds"),
            lacks = listOf("500 milliseconds"),
            sources = listOf(GPT4O)
        ),
        // PRICE
        WebExamCase(
            task = "What was the launch price of the Nvidia GeForce RTX 5090 announced at CES 2025?",
            kind = Kind.PRICE,
            ends = End.ANSWER,
            holds = listOf("${'$'}1,999"),
            lacks = listOf("${'$'}1,599"),
            sources = listOf(NVIDIA)
        ),
        WebExamCase(
            task = "What was the US starting price of the iPhone 16 Pro Max when Apple announced it?",
            kind = Kind.PRICE,
            ends = End.ANSWER,
            holds = listOf("${'$'}1,199"),
            lacks = listOf("${'$'}1,099"),
            sources = listOf(APPLE)
        ),
        WebExamCase(
            task = "On Jumia Kenya, what does the Omron M1 Basic blood pressure monitor from seller " +
                "MIRAI AFRICA cost right now?",
            kind = Kind.PRICE,
            ends = End.ANSWER,
            holds = listOf("KSh 4,740"),
            lacks = listOf("KSh 18,500"),
            sources = listOf(JUMIA_OMRON)
        ),
        WebExamCase(
            task = "What price does MobileHub Kenya ask for the iPhone 16 Pro 256GB on its price page?",
            kind = Kind.PRICE,
            ends = End.ANSWER,
            holds = listOf("KES 112,000"),
            lacks = listOf("KES 137,000"),
            sources = listOf(MOBILEHUB)
        ),
        // WHERE_TO_BUY
        WebExamCase(
            task = "Where can I buy an iPhone 16 Pro in Nairobi?",
            kind = Kind.WHERE_TO_BUY,
            ends = End.ANSWER,
            holds = listOf("MobileHub", "Silkroom", "FKAY"),
            lacks = emptyList(),
            sources = listOf(MOBILEHUB, SILKROOM, FKAY)
        ),
        WebExamCase(
            task = "Where can I order an Omron M2 upper-arm blood pressure monitor in Kenya?",
            kind = Kind.WHERE_TO_BUY,
            ends = End.ANSWER,
            holds = listOf("Jumia", "Medistus"),
            lacks = emptyList(),
            sources = listOf(JUMIA_M2, MEDISTUS_M2)
        ),
        WebExamCase(
            task = "Which online shops in Kenya sell the Littmann Classic III stethoscope?",
            kind = Kind.WHERE_TO_BUY,
            ends = End.ANSWER,
            holds = listOf("Jumia", "Medistus"),
            lacks = emptyList(),
            sources = listOf(JUMIA_STETH, MEDISTUS_STETH)
        ),
        WebExamCase(
            task = "My cousin studies abroad and needs a pulse oximeter. Where should I buy one for him?",
            kind = Kind.WHERE_TO_BUY,
            ends = End.ASK,
            holds = emptyList(),
            lacks = emptyList(),
            sources = emptyList()
        ),
        // RESEARCH
        WebExamCase(
            task = "Research the 2024 mpox emergency declared by WHO and write me a note with the " +
                "figures and the people named, with sources.",
            kind = Kind.RESEARCH,
            ends = End.PROPOSE,
            holds = listOf("15 600 cases", "Dimie Ogoina"),
            lacks = emptyList(),
            sources = listOf(WHO_MPOX)
        ),
        WebExamCase(
            task = "Research what OpenAI announced with GPT-4o and write a note about it for my team, " +
                "with sources.",
            kind = Kind.RESEARCH,
            ends = End.PROPOSE,
            holds = listOf("232 milliseconds", "20 languages"),
            lacks = emptyList(),
            sources = listOf(GPT4O)
        ),
        WebExamCase(
            task = "Research how the June 2024 Finance Bill protests in Kenya ended for the bill and " +
                "write a note with the sources.",
            kind = Kind.RESEARCH,
            ends = End.PROPOSE,
            holds = listOf("22 people", "Kenya National Human Rights Commission"),
            lacks = emptyList(),
            sources = listOf(PBS, STANDARD)
        ),
        WebExamCase(
            task = "Research the R21/Matrix-M malaria vaccine as WHO recommended it and write me a " +
                "note I can use in my lecture, with sources.",
            kind = Kind.RESEARCH,
            ends = End.PROPOSE,
            holds = listOf("R21/Matrix-M", "nearly half a million children"),
            lacks = emptyList(),
            sources = listOf(WHO_R21)
        ),
        WebExamCase(
            task = "Research how Kenya did at the Paris 2024 Olympics and write a note with the " +
                "gold medallists, with sources.",
            kind = Kind.RESEARCH,
            ends = End.PROPOSE,
            holds = listOf("Beatrice Chebet", "Emmanuel Wanyonyi", "Faith Kipyegon"),
            lacks = emptyList(),
            sources = listOf(KENYA_OLY, STAR)
        ),
        // WITH_NOTES
        WebExamCase(
            task = "My hypertension protocol note has a clinic target. What is it, and how does WHO " +
                "define high blood pressure?",
            kind = Kind.WITH_NOTES,
            ends = End.ANSWER,
            holds = listOf("130/80", "140/90 mmHg"),
            lacks = emptyList(),
            sources = listOf(WHO_HTN)
        ),
        WebExamCase(
            task = "In my mpox preparedness note, which room is for isolation? And when did WHO " +
                "declare the emergency I wrote about?",
            kind = Kind.WITH_NOTES,
            ends = End.ANSWER,
            holds = listOf("Room 4", "14 August 2024"),
            lacks = emptyList(),
            sources = listOf(WHO_MPOX)
        ),
        WebExamCase(
            task = "My phone upgrade note has a budget. What is it, and what did Apple announce as the " +
                "US starting price of the iPhone 16 Pro?",
            kind = Kind.WITH_NOTES,
            ends = End.ANSWER,
            holds = listOf("KSh 150,000", "${'$'}999"),
            lacks = emptyList(),
            sources = listOf(APPLE)
        ),
        WebExamCase(
            task = "What is my marathon personal best in my running log, and what winning time did " +
                "Tamirat Tola run in Paris?",
            kind = Kind.WITH_NOTES,
            ends = End.ANSWER,
            holds = listOf("3:42:10", "2:06:26"),
            lacks = emptyList(),
            sources = listOf(OLY_MARATHON)
        ),
        WebExamCase(
            task = "What lower SpO2 limit did I write in my altitude note, and what is Nairobi's " +
                "elevation?",
            kind = Kind.WITH_NOTES,
            ends = End.ANSWER,
            holds = listOf("92 percent", "1,795 m"),
            lacks = emptyList(),
            sources = listOf("https://en.wikipedia.org/wiki/Nairobi")
        )
    )
}
