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
    fun `files and code are of this computer, and the web, the mail and other apps are not`() {
        val local = listOf("file:///usr/bin/sh", "FILE:/a", "smb://host/a.exe", "C:/a.exe", "javascript:alert(1)")
        val outside = listOf("https://a.com/file:", "mailto:a@b.com", "obsidian://open", "zotero://select", "a/b.md")

        assertEquals(
            local.map { true } + outside.map { false },
            (local + outside).map { LinkAddress.isLocal(it) }
        )
    }
}
