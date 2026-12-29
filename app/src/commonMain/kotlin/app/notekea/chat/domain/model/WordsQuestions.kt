package app.notekea.chat.domain.model

/**
 * The small questions the chat's rules ask of a message, in place of lists of words in Spanish and English: each is
 * tried on messages in several languages its examples do not hold.
 */
internal object WordsQuestions {
    /** The tag a request names for notes. */
    val TAG = WordsQuestion(
        listOf(
            "tag" to
                "the tag to put on notes, alone, without the words around it. \"\" when the " +
                "message leaves the tag to you, or when the words only say which notes are " +
                "meant."
        ),
        listOf(
            "étiquette avec voyage les notes sur Rome" to
                """{"tag":"voyage"}""",
            "tag the recipes with eggs as breakfast" to
                """{"tag":"breakfast"}""",
            "ponle una etiqueta que le quede a mi nota de Dune" to
                """{"tag":""}""",
            "tag the notes I wrote with Pablo" to
                """{"tag":""}""",
            "etiqueta la nota de las arepas con lo que mejor le vaya" to
                """{"tag":""}"""
        )
    )

    /** What a request says of the note it has made: the template to make it from and what it is to hold. */
    val NEW_NOTE = WordsQuestion(
        listOf(
            "template" to
                "the words that name a template or model note the new note is to be made " +
                "from.",
            "holds" to
                "the words that say what the new note must have inside, beyond its name: a " +
                "text, a list, a summary, facts to gather. \"\" when the message only gives " +
                "the note's name, place, day or template, or only says who or what it is for " +
                "or about."
        ),
        listOf(
            "crée une note Courses dans Maison" to
                """{"template":"","holds":""}""",
            "crea una nota Autores con cada libro y su autor" to
                """{"template":"","holds":"con cada libro y su autor"}""",
            "crie uma nota de cliente para Durand com o modelo Cliente" to
                """{"template":"o modelo Cliente","holds":""}""",
            "new empty note called Weekly list" to
                """{"template":"","holds":""}""",
            "Notiz für das Gartenprojekt in Projekte" to
                """{"template":"","holds":""}"""
        )
    )

    /** Whether a new note is asked for, beside notes that are changed. */
    val NOTE_ASKED = WordsQuestion(
        listOf(
            "note" to
                "the words that ask for a new note, page or list to be made. \"\" when the " +
                "message only changes, adds to or asks about notes that are there."
        ),
        listOf(
            "metti le ricette nuove in Cucina" to
                """{"note":""}""",
            "una nota por cada libro y luego agrégalos a Lecturas" to
                """{"note":"una nota por cada libro"}""",
            "add the train times to my trip note" to
                """{"note":""}""",
            "start a list of films to see" to
                """{"note":"start a list of films to see"}"""
        )
    )

    /** Whether the chat itself is asked to keep a fact in mind. */
    val REMEMBER = WordsQuestion(
        listOf(
            "remember" to
                "the words that ask the app itself to keep a fact in mind from now on. \"\" " +
                "when they ask for something written, noted or saved in a note, or for a " +
                "reminder of something to do."
        ),
        listOf(
            "retiens que je suis végétarien" to
                """{"remember":"retiens que"}""",
            "anota que el plomero cobra 40" to
                """{"remember":""}""",
            "write this down: the code is 5521" to
                """{"remember":""}""",
            "a partir de ahora háblame de tú" to
                """{"remember":"a partir de ahora"}""",
            "yes, save it" to
                """{"remember":""}"""
        )
    )

    /** The sites a message judges: the ones to rely on, then the ones not to. */
    val SITES_JUDGED = WordsQuestion(
        listOf(
            "trusted" to
                "the web sites the person says are reliable, or to be trusted or preferred. \"\" when " +
                "they say it of none.",
            "not_trusted" to
                "the web sites the person says are not reliable, or not to be trusted, used or read. " +
                "\"\" when they say it of none."
        ),
        listOf(
            "retiens que lemonde.fr est fiable" to
                """{"trusted":"lemonde.fr","not_trusted":""}""",
            "recuerda no usar foros.net" to
                """{"trusted":"","not_trusted":"foros.net"}""",
            "from now on trust recipes.example, never rumors.info" to
                """{"trusted":"recipes.example","not_trusted":"rumors.info"}""",
            "merk dir, dass mein Blog garten.de heißt" to
                """{"trusted":"","not_trusted":""}"""
        )
    )

    /** What keeps a line out of the chat's memory: a private fact, or a guess. */
    val UNKEPT = WordsQuestion(
        listOf(
            "private" to
                "the words that give a password, a PIN or another secret, an illness or its treatment, or " +
                "what someone earns or owes. \"\" for anything else, such as a diet or an allergy.",
            "guess" to
                "the words that say it is only a guess: that it seems so, may be so or is likely. \"\" " +
                "when it is said as a fact."
        ),
        listOf(
            "mon mot de passe est tulipe" to
                """{"private":"mon mot de passe est tulipe","guess":""}""",
            "Tante Pin wohnt in Köln" to
                """{"private":"","guess":""}""",
            "tomo pastillas para la tensión" to
                """{"private":"tomo pastillas para la tensión","guess":""}""",
            "Nora est probablement la voisine" to
                """{"private":"","guess":"probablement"}""",
            "ich vertrage keine Nüsse" to
                """{"private":"","guess":""}""",
            "the salary notes go in Work" to
                """{"private":"","guess":""}"""
        ),
        "a line to remember"
    )

    /** What is asked to be answered, beside what is asked to be done. */
    val QUESTION = WordsQuestion(
        listOf(
            "question" to
                "the words that ask something the person wants answered, a fact or an " +
                "explanation. \"\" when the message only asks for things to be done, even " +
                "when it asks as a question, with \"can you\" or \"please\"."
        ),
        listOf(
            "wie lange hält Zement? und trag es in Haus ein" to
                """{"question":"wie lange hält Zement?"}""",
            "¿me cambias el título a Viaje? gracias!" to
                """{"question":""}""",
            "could you tag my recipes with dinner?" to
                """{"question":""}""",
            "add milk to the shopping list and tell me what else is on it" to
                """{"question":"tell me what else is on it"}"""
        )
    )

    /** Whether a search looks for where to buy something: it is made in the person's country. */
    val BUYING = WordsQuestion(
        listOf(
            "buying" to
                "the words that ask where to buy something, or for a shop or an offer. \"\" when they " +
                "ask what something costs, or anything else."
        ),
        listOf(
            "wo kann ich Zement kaufen" to
                """{"buying":"wo kann ich Zement kaufen"}""",
            "how long does cement last" to
                """{"buying":""}""",
            "cheap hiking boots" to
                """{"buying":"cheap hiking boots"}""",
            "historia de la tienda Zara" to
                """{"buying":""}""",
            "combien coûte un vélo" to
                """{"buying":""}"""
        )
    )

    /** Whether a search looks for how to reach a person. */
    val CONTACT = WordsQuestion(
        listOf(
            "contact" to
                "the words that ask for the phone, the address, the email or another way to " +
                "reach a person. \"\" when the words ask for anything else."
        ),
        listOf(
            "numéro de portable de Claire Petit" to
                """{"contact":"numéro de portable"}""",
            "Claire Petit cookbook" to
                """{"contact":""}""",
            "oven temperature number for bread" to
                """{"contact":""}""",
            "where does Pablo Ruiz live" to
                """{"contact":"where does Pablo Ruiz live"}"""
        )
    )

    /** What is to be searched, when the words call it the person's own. */
    val OWN_SEARCHED = WordsQuestion(
        listOf(
            "mine" to
                "what is to be searched or looked up, when the words call it the person's " +
                "own (my, mine). \"\" when what is searched is anything else, and when my is " +
                "said only of what it is for or of where it is to be put."
        ),
        listOf(
            "cherche en ligne mon journal de voyage" to
                """{"mine":"mon journal de voyage"}""",
            "busca en internet opiniones del libro Emma" to
                """{"mine":""}""",
            "search the web for a plan for my garden" to
                """{"mine":""}""",
            "look online for my packing list" to
                """{"mine":"my packing list"}""",
            "busca horarios de museos y ponlos en mi agenda" to
                """{"mine":""}"""
        )
    )

    /** What is to be searched, when the words do not name it: only the notes or the chat before them do. */
    val UNNAMED = WordsQuestion(
        listOf(
            "unnamed" to
                "what is to be searched or looked up, when the words point at it without naming it and only the " +
                "person's notes or what was said before tell what it is. \"\" when the words name what is " +
                "searched, whatever else they ask."
        ),
        listOf(
            "cherche en ligne le prix du deuxième" to
                """{"unnamed":"le deuxième"}""",
            "such im Netz Rezensionen zum Roman Momo" to
                """{"unnamed":""}""",
            "look up online the opening hours of the places on my trip list" to
                """{"unnamed":"the places on my trip list"}""",
            "busca en internet horarios del museo del Prado y ponlos en mi nota de Madrid" to
                """{"unnamed":""}""",
            "search the web for more on that" to
                """{"unnamed":"that"}"""
        )
    )

    /** The words of a text given that name a day or a time. */
    val WHEN = WordsQuestion(
        listOf(
            "when" to
                "the words that name a day, a date, an hour or a period of time. \"\" when no words do."
        ),
        listOf(
            "Milch kaufen\nOma am Sonntag anrufen" to
                """{"when":"am Sonntag"}""",
            "call the bank\nbuy bread" to
                """{"when":""}""",
            "pagar la luz hoy" to
                """{"when":"hoy"}"""
        ),
        "a list or a text"
    )

    /** The words a request dictates, to be written as they are said. */
    val DICTATED = WordsQuestion(
        listOf(
            "text" to
                "the words the person dictates, to be written in the note as they say them. \"\" when the message " +
                "says what to write or what it is about instead of giving the words, or names only the note, its " +
                "place or its sources."
        ),
        listOf(
            "notiere: Oma ruft am Sonntag an" to
                """{"text":"Oma ruft am Sonntag an"}""",
            "escribe una nota con lo que sabemos de Marta: edad, trabajo, gustos" to
                """{"text":""}""",
            "write down that the gate code is 5521" to
                """{"text":"the gate code is 5521"}""",
            "new note called Films" to
                """{"text":""}""",
            "make a note of what Ana said" to
                """{"text":""}""",
            "busca el horario y anótalo en Viaje" to
                """{"text":""}"""
        )
    )

    /** What the lines under a request's first say of how to write its note, beside the text to keep in it. */
    val HOW_WRITTEN = WordsQuestion(
        listOf(
            "how" to
                "the words under the first line that tell the app how to write the note or what to do with it, and " +
                "are no text of the note. \"\" when all under the first line is what the note is to say."
        ),
        listOf(
            "Neue Notiz Einkauf\nMilch\nEier" to
                """{"how":""}""",
            "write a note about composting\nkeep it under ten lines" to
                """{"how":"keep it under ten lines"}""",
            "crea la nota Viaje\nVuelo a las 9\nponla en la carpeta Personal" to
                """{"how":"ponla en la carpeta Personal"}""",
            "note pour Léa\nPenser au gâteau et rappeler demain" to
                """{"how":""}"""
        )
    )

    /** Whether the value of a property is left to the chat, now or when it asked for it. */
    val LEFT_TO_CHAT = WordsQuestion(
        listOf(
            "left" to
                "the words that leave it to the app to choose what to write. \"\" when the message gives the value, " +
                "or names only what to fill in and says nothing of who chooses."
        ),
        listOf(
            "mets une ambiance à ma note Lisbonne, celle que tu veux" to
                """{"left":"celle que tu veux"}""",
            "set a status on the trip note" to
                """{"left":""}""",
            "gib dem Rezept eine Schwierigkeit\nentscheide du" to
                """{"left":"entscheide du"}""",
            "pon la prioridad del plan en alta" to
                """{"left":""}""",
            "give the garden note a mood, whatever suits it" to
                """{"left":"whatever suits it"}""",
            "füge dem Buch einen Autor hinzu" to
                """{"left":""}"""
        )
    )

    /** Whether the person says yes to what the app put to them. */
    val ACCEPTED = WordsQuestion(
        listOf(
            "accepted" to
                "the words of the person's answer, the last line, that say yes to what the question proposes. " +
                "\"\" when the answer says no, doubts, or gives something else in its place."
        ),
        listOf(
            "Soll ich sie auf Freitag legen?\nJa, bitte" to
                """{"accepted":"Ja, bitte"}""",
            "Shall I mark it as urgent?\nNo" to
                """{"accepted":""}""",
            "Je la mets au 3 juin ?\nplutôt sans date" to
                """{"accepted":""}""",
            "¿La muevo a Trabajo?\ndale" to
                """{"accepted":"dale"}""",
            "Coloco para segunda ou terça?\nterça" to
                """{"accepted":""}"""
        ),
        "an app's question and the person's answer to it"
    )

    /** Whether what is written is to have places left empty. */
    val BLANKS = WordsQuestion(
        listOf(
            "blanks" to
                "the words that ask for an empty form, a template or a free space, which the " +
                "person will fill in later. \"\" when a fact is to be found or written, even " +
                "one the message does not give."
        ),
        listOf(
            "crée un modèle de recette" to
                """{"blanks":"un modèle de recette"}""",
            "add the dates to the plan" to
                """{"blanks":""}""",
            "una tabla de gastos para llenar yo" to
                """{"blanks":"para llenar yo"}""",
            "write when each vegetable is planted" to
                """{"blanks":""}""",
            "ajoute le prix du billet à Voyage" to
                """{"blanks":""}""",
            "deja un hueco para el precio" to
                """{"blanks":"deja un hueco"}"""
        )
    )
}
