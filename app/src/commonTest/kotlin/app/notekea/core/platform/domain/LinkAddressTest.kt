package app.notekea.core.platform.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** Addresses as notes and web pages write them, made ones the system can take. */
class LinkAddressTest {
    @Test
    fun `what no URI may hold is encoded, and what is encoded or allowed stays`() {
        val addresses = mapOf(
            "https://a.com/x[1]" to "https://a.com/x%5B1%5D",
            "https://a.com/50%" to "https://a.com/50%25",
            "https://a.com/a^b?q={a}|b" to "https://a.com/a%5Eb?q=%7Ba%7D%7Cb",
            "https://a.com/a%20b%5B1%5D" to "https://a.com/a%20b%5B1%5D",
            "https://a.com/Ñandú 😀" to "https://a.com/%C3%91and%C3%BA%20%F0%9F%98%80",
            "https://a.com/p#one#two" to "https://a.com/p#one%23two",
            "https://españa.es/a?b=c&d=e;f#g" to "https://españa.es/a?b=c&d=e;f#g",
            "http://[2001:db8::1]:80/a" to "http://[2001:db8::1]:80/a",
            "mailto:ana@a.com?subject=Hi there" to "mailto:ana@a.com?subject=Hi%20there",
            "obsidian://open?vault=Mis notas" to "obsidian://open?vault=Mis%20notas"
        )

        assertEquals(addresses.values.toList(), addresses.keys.map { LinkAddress.encoded(it) })
    }

    @Test
    fun `files are of this computer, a page, a message and a note are shown, and any other scheme needs a yes`() {
        val local = listOf("file:///usr/bin/sh", "FILE:/a", "C:/a.exe")
        val shown = listOf("https://a.com/file:", "HTTP://a.com", "mailto:a@b.com", "obsidian://open", "a/b.md")
        val asked =
            listOf("search:query=x", "ssh://host", "dav+sd://host", "smb://host/a", "javascript:x", "zotero://x")

        assertEquals(
            local.map { true to false } + shown.map { false to false } + asked.map { false to true },
            (local + shown + asked).map { LinkAddress.isLocal(it) to LinkAddress.needsYes(it) }
        )
    }
}
