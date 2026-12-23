package app.notekea.chat.domain.sources

import app.notekea.core.notes.domain.TextFolder
import kotlin.test.Test
import kotlin.test.assertEquals

/** The country a web search is made in. */
class CountriesTest {
    @Test
    fun `a country named in English or Spanish, with or without its accents, is its code, and none is null`() {
        assertEquals(
            listOf("MX", "CO", "ES", "CR", null),
            listOf(
                "where can I buy a French press in Mexico?",
                "I live in Bogotá, Colombia",
                "¿dónde compro una cafetera en España?",
                "precio del café en Costa Rica",
                "where can I buy a French press?"
            ).map { Countries.codeIn(it) }
        )
    }

    // The bug hunt of 2026-11-17 (E8): "usa" (the verb) and "chile" (the food) were countries, and the first country
    // was the first of the list, not of the text.
    @Test
    fun `a name that is also a word is a country only after a preposition, and the first named wins`() {
        assertEquals(
            listOf("CO", null, "CL", "US", "US", "PE"),
            listOf(
                "usa la web para ver el precio del café en Colombia",
                "una salsa de chile para el chile relleno",
                "vivo en Chile",
                "where to buy it in the USA",
                "precio en EE. UU.",
                "vuelos de Perú a Colombia"
            ).map { Countries.codeIn(it) }
        )
    }

    // The web's runs of 2026-12-02: seventeen of the forty people of its unsealed exams lived in a country the table
    // did not have (Australia, India, the UK) or wrote it as an address ends ("Austin, Texas, USA"), so each search
    // for where to buy asked them where they live.
    @Test
    fun `a country is known as an address ends with it, the last of the names of one place`() {
        assertEquals(
            listOf("US", "CL", "GB", "IN", "PA", "CO", "IL", "AU", "GB"),
            listOf(
                "I live near Webster City, Hamilton County, Iowa, USA.",
                "Vivo en Valparaíso, Chile.",
                "I live in Edinburgh, Scotland, UK. I work as a university librarian.",
                "I live in Bengaluru (Bangalore), India, in Jayanagar.",
                "Vivo en Ciudad de Panamá, Panamá (Villa Lucre).",
                "Vivo en Armenia, Quindío, Colombia.",
                "I live in Haifa, Israel.",
                "Where can I buy Felco No 2 secateurs in Australia?",
                "Which UK shops sell the Nintendo Switch 2?"
            ).map { Countries.codeIn(it) }
        )
    }

    @Test
    fun `a name that is also a word or a person's is no country away from a place`() {
        assertEquals(
            listOf(null, null, null, null, null, "TR", "JO", "US"),
            listOf(
                "where can I buy a turkey for Thanksgiving?",
                "what does Jordan want for his birthday?",
                "¿dónde compro tomate, chile y cebolla?",
                "can they deliver to us by Friday?",
                "what was the US launch price of the RTX 5090?",
                "flights from Turkey",
                "I live in Amman, Jordan",
                "where can I buy it in the US?"
            ).map { Countries.codeIn(it) }
        )
    }

    // The code review of 2026-12-03: a person's name after a comma was an address's country, and a state of the
    // United States named after a country was that country.
    @Test
    fun `a name after a comma is a country only in an address said as such, and a new place is not the old one`() {
        assertEquals(
            listOf(null, null, "GE", null, null, "US"),
            listOf(
                "Thanks, Jordan, for the list",
                "invite Ana, Chad and Georgia to the dinner",
                "I live in Tbilisi, Georgia",
                "I live in Albuquerque, New Mexico",
                "Vivo en Santa Fe, Nuevo México",
                "I live in Santa Fe, New Mexico, USA"
            ).map { Countries.codeIn(it) }
        )
    }

    @Test
    fun `a longer name is not read as the shorter one inside it`() {
        assertEquals(
            listOf("GQ", "GB", "NG", "PG", "DO", "KP"),
            listOf(
                "Vivo en Malabo, Guinea Ecuatorial",
                "I live in Belfast, Northern Ireland",
                "I live in Lagos, Nigeria",
                "I live in Port Moresby, Papua New Guinea",
                "Vivo en Santiago de los Caballeros, República Dominicana",
                "noticias de Corea del Norte"
            ).map { Countries.codeIn(it) }
        )
    }

    // The review of 2026-12-23: "Chile." was no country, and the search went anywhere without a word.
    @Test
    fun `what is answered to which country is the one it names, however it is said`() {
        assertEquals(
            listOf("CL", "US", "JO", "CL", null),
            listOf("Chile.", "the USA", "Jordan please", "Valparaíso, Chile", "by the sea").map {
                Countries.codeAnswered(it)
            }
        )
    }

    @Test
    fun `a country's name is the one a search is written with, and a code not known has none`() {
        assertEquals(
            listOf("Australia", "United Kingdom", "Republica Dominicana", null),
            listOf("AU", "gb", "DO", "ZZ").map { Countries.nameOf(it) }
        )
    }

    // The table is read by its names: one written with a capital or an accent, or under two countries, is never
    // found.
    @Test
    fun `every name of the table is written folded and is one country's alone`() {
        val names = CountryNames.BY_CODE.values.flatten()

        val unfolded = names.filter {
            it != TextFolder.fold(it)
        }

        val unknown = CountryNames.ALSO_WORDS - names.toSet()

        assertEquals(
            listOf<Any>(names.size, emptyList<String>(), emptySet<String>()),
            listOf(names.toSet().size, unfolded, unknown)
        )
    }
}
