package app.notekea.core.memory.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class MemoryEditTest {
    private val note =
        """
        # Memory

        ## People and names
        - "Laura" is [[Laura Castro]] <!-- 2026-11-15, chat: asked back -->

        ## Sources
        - Trusted: fao.org <!-- 2026-11-15, chat: you said -->
        """.trimIndent() + "\n"

    private fun remembered(
        line: String,
        section: MemorySection,
        into: String = note
    ) = MemoryEdit.remembered(
        into,
        line,
        section,
        "2026-11-16, chat: you said"
    )

    @Test
    fun `a line goes last under its section, and a section the note lacks is added at its end`() {
        assertEquals(
            listOf(
                """
                # Memory

                ## People and names
                - "Laura" is [[Laura Castro]] <!-- 2026-11-15, chat: asked back -->
                - "my sister" is [[Rosa Quesada]] <!-- 2026-11-16, chat: you said -->

                ## Sources
                - Trusted: fao.org <!-- 2026-11-15, chat: you said -->
                """.trimIndent() + "\n",
                note.trimEnd() + "\n\n## Areas\n- \"work\" is `Trabajo/` <!-- 2026-11-16, chat: you said -->\n",
                "# Memory\n\n## How I like answers\n- Short <!-- 2026-11-16, chat: you said -->\n"
            ),
            listOf(
                remembered("\"my sister\" is [[Rosa Quesada]]", MemorySection.PEOPLE),
                remembered("\"work\" is `Trabajo/`", MemorySection.AREAS),
                remembered("Short", MemorySection.ANSWERS, "")
            )
        )
    }

    // docs/agent-memory.md: a line that contradicts one already kept replaces it; two lines never disagree.
    @Test
    fun `a name said again, or a site said again, replaces the line that said it before`() {
        val laura = remembered("\"Laura\" is [[Laura Méndez]]", MemorySection.PEOPLE)
        val fao = remembered("Not trusted: fao.org", MemorySection.SOURCES)

        assertEquals(
            listOf(
                listOf(true, false),
                listOf(true, false)
            ),
            listOf(
                listOf("[[Laura Méndez]]" in laura, "[[Laura Castro]]" in laura),
                listOf("Not trusted: fao.org" in fao, "- Trusted: fao.org" in fao)
            )
        )
    }

    // Bug hunt S9: a line of another section was overwritten, and a line's second name was not seen as said again.
    @Test
    fun `only a line of the same section clashes, by any of its names`() {
        val twoSections =
            """
            # Memory

            ## Areas
            - "work" is [[Work]] <!-- 2026-11-15, chat: you said -->

            ## People and names
            - "Laura" and "Lau" are [[Laura Castro]] <!-- 2026-11-15, chat: asked back -->
            """.trimIndent() + "\n"

        val work = remembered("\"work\" is [[Ana Work]]", MemorySection.PEOPLE, twoSections)

        val lau = remembered("\"Lau\" is [[Laura Méndez]]", MemorySection.PEOPLE, twoSections)

        assertEquals(
            listOf(true, true, true, true),
            listOf(
                "- \"work\" is [[Work]]" in work,
                "[[Ana Work]]" in work,
                "- \"Laura\" are [[Laura Castro]] <!-- 2026-11-15, chat: asked back -->" in lau,
                "[[Laura Méndez]]" in lau
            )
        )
    }

    // The whole older line was replaced, and only its first site was looked at.
    @Test
    fun `a site said again leaves its older line, and the others on it stay`() {
        val sources = "# Memory\n\n## Sources\n"
        val origin = "<!-- 2026-11-16, chat: you said -->"
        val prose = "- Compare fao.org with who.int"

        assertEquals(
            listOf(
                "$sources- Trusted: who.int <!-- mine -->\n- Not trusted: fao.org $origin\n",
                "$sources- Not trusted: a.org\n- Trusted: b.org $origin\n",
                "$sources- Trusted: fao.org $origin\n",
                "$sources$prose\n- Trusted: fao.org $origin\n"
            ),
            listOf(
                "- Trusted: fao.org, who.int <!-- mine -->" to "Not trusted: fao.org",
                "- Not trusted: a.org, b.org" to "Trusted: b.org",
                "- Trusted: fao.org\n- Not trusted: FAO.org" to "Trusted: fao.org",
                prose to "Trusted: fao.org"
            ).map { (old, new) -> remembered(new, MemorySection.SOURCES, "$sources$old\n") }
        )
    }

    // The code review of 2026-11-22: a heading with two spaces after `##` was read but not
    // found by the edit, and got a second section.
    @Test
    fun `a line goes under its heading however many spaces the heading was written with`() {
        val spaced = "# Memory\n\n##  Sources\n- Trusted: fao.org\n"

        assertEquals(
            "# Memory\n\n##  Sources\n- Trusted: fao.org\n" +
                "- Trusted: who.int <!-- 2026-11-16, chat: you said -->\n",
            remembered("Trusted: who.int", MemorySection.SOURCES, spaced)
        )
    }

    @Test
    fun `a line forgotten is taken out whatever its origin, and a line the note lacks changes nothing`() {
        assertEquals(
            listOf(false, note),
            listOf(
                "Laura" in MemoryEdit.forgotten(
                    note,
                    "\"Laura\" is [[Laura Castro]]"
                ),
                MemoryEdit.forgotten(note, "Recipes go in `Cocina/`")
            )
        )
    }

    // The code review of 2026-12-11: clearing a field of Settings took the same words out of every section.
    @Test
    fun `a field cleared is taken out of its section only`() {
        val withFields =
            """
            # Memory

            ## About me
            - Country: Spain <!-- settings -->

            ## Notes
            - Country: Spain <!-- chat: you said -->
            """.trimIndent() + "\n"

        val cleared = MemoryEdit.withField(
            withFields,
            MemorySection.ABOUT,
            "Country: ",
            "",
            "settings"
        )

        assertEquals(
            listOf("", "Spain"),
            listOf(MemorySection.ABOUT, MemorySection.OTHER).map {
                MemoryEdit.fieldOf(cleared, it, "Country: ")
            }
        )
    }
}
