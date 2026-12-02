package app.notekea.clips.data

import org.jsoup.nodes.Document

/**
 * A page React streams (Next.js and others) ends with its late parts hidden, `<div hidden id="S:0">`, and script calls
 * that move each into its `<template>`: `$RC("B:0","S:0")`, `$RS("S:1","P:1")`. Read without scripts it reads empty (a
 * price page held its price only there), so the parts are put in place as the script would.
 */
internal object StreamedParts {
    fun place(document: Document) {
        val calls = document
            .select("script")
            .flatMap { script -> CALL.findAll(input = script.data()) }

        calls.forEach { call ->
            val (name, first, second) = call.destructured
            // $RC names the place first, $RS the part first.
            val (place, part) = if (name == "RC") first to second else second to first
            val template = document.getElementById(place) ?: return@forEach
            val hidden = document.getElementById(part) ?: return@forEach
            hidden.childNodes().toList().forEach { template.before(it) }
            template.remove()
            hidden.remove()
        }
    }

    private val CALL = Regex(pattern = "\\$(RC|RS)\\(\"([^\"]+)\",\"([^\"]+)\"\\)")
}
