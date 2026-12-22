package app.notekea.clips.domain

import app.notekea.core.domain.markdown.WebAddress

/**
 * The pages a page has under its own path ([prefix]), as a documentation site's index does, from its llms.txt, its
 * sitemap or its links; at most [MAX_PAGES], [more] says how many were left out. A news page has none.
 */
data class SectionLinks(
    val prefix: String,
    val urls: List<String>,
    val more: Int,
    // What each page is, when the site says it (llms.txt: "Axiom: send traces to Axiom"), by its address.
    val about: Map<String, String> = emptyMap(),
    // The pages past the first [MAX_PAGES], clipped only when the person asks for all of them.
    val rest: List<String> = emptyList(),
    // Found in the page's own links, not in an index of the site: the pages those link may be followed too.
    val canGoDeeper: Boolean = false,
    // The pages are under the page itself ("/documentation/…" for "/documentation"), not only beside it.
    val isUnderPage: Boolean = false,
    // The page is a list of links more than a text: its pages are likely lists too, the articles a level down.
    val isIndex: Boolean = false
) {
    /**
     * The pages are only what the page links beside it in the site's first folder ("/wiki/"), the whole site: its other
     * subjects, as an encyclopedia's articles, not a section a pasted page is asked about. A site's index that lists
     * them makes them a section.
     */
    val isOtherSubjects: Boolean
        get() {
            val isOnlyLinked = canGoDeeper && !isUnderPage
            return isOnlyLinked && isFirstFolder(prefix)
        }

    /** Every page, the [rest] too: what "all of them" clips. */
    fun everyPage(): SectionLinks = copy(
        urls = urls + rest,
        more = 0,
        rest = emptyList()
    )

    /** At most [pages] of them, the others counted in [more]. */
    fun most(pages: Int): SectionLinks = copy(
        urls = urls.take(pages),
        more = (urls.size - pages).coerceAtLeast(0),
        rest = urls.drop(pages)
    )

    /** What the page at [url] is: what the site says of it, or the words of its address. */
    fun aboutOf(url: String): String = about[url] ?: wordsOf(url)

    /** At most [MAX_PAGES], the first of [chosen] (the most valuable first), kept in the site's own order. */
    fun capped(chosen: List<String> = urls): SectionLinks {
        val kept = chosen.take(MAX_PAGES).toSet()

        // The rest in the same order of value, then any page the order left out.
        val rest = chosen.filterNot {
            it in kept
        } + urls.filterNot {
            it in kept || it in chosen
        }

        return copy(
            urls = urls.filter {
                it in kept
            },
            more = urls.size - kept.size,
            rest = rest
        )
    }

    companion object {
        const val MAX_PAGES = 30

        // A link of the page, never a stylesheet's or a font's address in its head (Wikipedia's "auth.wikimedia.org").
        // Quoted or not: Node.js's minified docs write href=assert.html. The address ends at its '#': the code review
        // of 2026-12-11 found href="/docs/install#linux" dropped whole, as the quote had to follow the address.
        private val HREF = Regex(
            "<a\\b[^>]*?\\bhref\\s*=\\s*(?:\"([^\"#]*)[^\"]*\"|'([^'#]*)[^']*'|([^\\s>#\"']+))",
            RegexOption.IGNORE_CASE
        )

        private val ORIGIN = Regex(
            "^(https?://[^/?#]+)(/[^?#]*)?",
            RegexOption.IGNORE_CASE
        )

        private val FILES = Regex(
            "\\.(png|jpe?g|gif|svg|webp|ico|css|js|json|xml|pdf|zip|gz|mp4|mp3|woff2?|ttf)$",
            RegexOption.IGNORE_CASE
        )

        // What a site's software serves beside its pages (WordPress's feeds and API): never a page to clip.
        private val NAMESPACE = Regex("(^|/)[A-Z][A-Za-z_]*:")

        private val MACHINE = Regex(
            "/(feed|wp-json|wp-includes|wp-content|wp-admin|xmlrpc\\.php|cdn-cgi)(/|$)|\\.php$",
            RegexOption.IGNORE_CASE
        )

        // "/2026/11/11/eeuu/": a news site's day, whose pages are other stories, not a section (CNN).
        private val DATED = Regex("/\\d{4}/\\d{1,2}/")

        // A news site's or a blog's folder, whose pages are other stories (WCK's /es/news/).
        private val NEWS = Regex(
            "/(news|noticias|noticia|blog|blogs|posts?|articles?|articulos?|stories|press|prensa)/",
            RegexOption.IGNORE_CASE
        )

        /** The links [page] writes under its path, at most [MAX_PAGES]. */
        fun of(page: FetchedPage): SectionLinks = within(
            page.url,
            linksIn(page)
        ).capped()

        /** The deepest the links are followed, and the most pages a clip that goes deeper than one level takes. */
        const val MAX_DEPTH = 3

        /** How many pages beside a page are still its section: fewer in a site's first folder ("/wiki/"). */
        fun mostBeside(prefix: String): Int = if (isFirstFolder(prefix)) MOST_BESIDE_TOP else MOST_BESIDE

        // "https://x.org/wiki/": a site's first folder, or the site itself.
        private fun isFirstFolder(prefix: String): Boolean {
            val folders = prefix
                .substringAfter(delimiter = "://")
                .trim('/')
                .count { it == '/' }

            return folders <= 1
        }

        private const val MOST_BESIDE_TOP = 60
        private const val MOST_BESIDE = 200
        const val MAX_DEEP_PAGES = 150

        // "The whole documentation": every level, and far more pages.
        const val FULL_DEPTH = 8
        const val MAX_FULL_PAGES = 1_000

        /**
         * The pages [page] links under [prefix] that are not among [known] yet: what one more level of a section adds
         * (a documentation's pages link the pages under them).
         */
        fun newUnder(prefix: String, page: FetchedPage, known: Collection<String>): List<String> {
            val (origin, _) = partsOf(prefix) ?: return emptyList()
            val folder = prefix.removePrefix(origin)

            val knownKeys = known.map { keyOf(it, origin) }.toSet()

            return linksIn(page = page)
                .map { WebAddress.withoutFragment(it.substringBefore('?')) }
                .filter {
                    it.startsWith(origin) && isPage(it)
                }.distinctBy { keyOf(it, origin) }
                .filter {
                    val key = keyOf(it, origin)
                    key.startsWith(folder) && key !in knownKeys
                }
        }

        /** The addresses [page] links, whole. */
        fun linksIn(page: FetchedPage): List<String> {
            val (origin, path) = partsOf(page.url) ?: return emptyList()

            return HREF
                .findAll(input = page.html)
                .mapNotNull { match ->
                    // An empty href="" has none: docs.python.org's would stop the search.
                    match
                        .groupValues
                        .drop(n = 1)
                        .firstOrNull { it.isNotEmpty() }
                        ?.trim()
                }.mapNotNull { resolved(it, origin, path) }
                .toList()
        }

        /**
         * Of [candidates] (a site's index, its sitemap, or a page's links), all those under the page at
         * [url]; beside it in its folder, only those the page itself [linked] (a flat docs site lists every page of it
         * in its index).
         */
        fun within(
            url: String,
            candidates: List<String>,
            linked: List<String>? = null
        ): SectionLinks {
            val (origin, path) = partsOf(url) ?: return none(url)
            val self = normalized(path)

            val pages = candidates
                .map { WebAddress.withoutFragment(it.substringBefore('?')) }
                .filter {
                    it.startsWith(origin) && isPage(it)
                }.distinctBy { keyOf(it, origin) }
                .filter {
                    keyOf(url = it, origin = origin) != self
                }

            // The page as a folder first ("/develop" holds "/develop/ui"), else the folder it is in
            // ("/integrations/introduction" beside "/integrations/axiom").
            val keys = pages.map { keyOf(it, origin) }

            val own = "$self/"
            val parent = self.substringBeforeLast(delimiter = '/') + "/"
            val folder = if (keys.any { it.startsWith(own) }) own else parent

            val isNews = DATED.containsMatchIn(folder) || NEWS.containsMatchIn(folder)

            if (isNews) return none(origin + folder)

            val isBeside = folder != own

            val linkedKeys = linked?.map { keyOf(it, origin) }?.toSet()

            val under = pages.filterIndexed { index, _ ->
                val key = keys[index]

                key.startsWith(folder) && (
                    !isBeside ||
                        linkedKeys == null ||
                        key in linkedKeys
                )
            }

            return SectionLinks(
                origin + folder,
                under,
                0,
                isUnderPage = !isBeside
            )
        }

        // An address of a page, not of a file or of something the site's software serves to programs.
        private fun isPage(url: String): Boolean {
            // "Special:Random", "Help:Contents": a wiki's own pages, never an article. Looked for in the path only and
            // as a capitalized word before the ':' (the code review of 2026-12-11): a port ("x.com:8443") or a REST
            // method ("projects.locations:list") dropped every page.
            val path = url
                .substringAfter(delimiter = "://")
                .substringAfter('/', "")

            val isNamespace = NAMESPACE.containsMatchIn(path)

            return !isNamespace &&
                !FILES.containsMatchIn(url) &&
                !MACHINE.containsMatchIn(url)
        }

        /** Where a site may keep a file [name] about the page at [url]: its folder and each above it, deepest first. */
        fun placesAbove(url: String, name: String): List<String> {
            val (origin, path) = partsOf(url) ?: return emptyList()

            val folders = path
                .trim('/')
                .split('/')
                .dropLast(n = 1)
                .filter { it.isNotEmpty() }

            return (folders.size downTo 0).map { depth ->
                val folder = folders.take(n = depth).joinToString("/")
                if (folder.isEmpty()) "$origin/$name" else "$origin/$folder/$name"
            }
        }

        /** "https://kotlinlang.org/docs/_llms/android-overview.txt" as "android overview". */
        fun wordsOf(url: String): String = url
            .substringAfter(delimiter = "://")
            .substringAfter(delimiter = '/')
            .replace(PageAddress.COPY, replacement = "")
            .split('/', '-', '_')
            .filter {
                it.isNotEmpty() &&
                    it != "docs" &&
                    it != "llms"
            }.takeLast(n = WORDS_PARTS)
            .joinToString(" ")

        private const val WORDS_PARTS = 3

        private fun partsOf(url: String): Pair<String, String>? = ORIGIN
            .find(url)
            ?.let {
                it.groupValues[1] to it.groupValues[2].ifEmpty { "/" }
            }

        private fun keyOf(
            url: String,
            origin: String
        ): String = normalized(url.removePrefix(origin))

        // Compared with the folder as the site writes it, so in its case.
        private fun normalized(path: String): String = PageAddress.keyOf(
            path,
            true
        )

        private fun none(prefix: String) = SectionLinks(
            prefix,
            emptyList(),
            0
        )

        // An address as the browser reads it from the page at [origin][path]: whole, from the root, or beside it,
        // its "." and ".." walked; null for what is no address of a page (a script, a mail, text left by a template).
        private fun resolved(href: String, origin: String, path: String): String? {
            val isWhole = href.startsWith("http://") || href.startsWith("https://")

            return when {
                href.isEmpty() || BROKEN.containsMatchIn(href) -> null
                isWhole -> walked(href)
                href.startsWith("//") -> walked(origin.substringBefore(delimiter = "//") + href)
                href.startsWith("/") -> walked(origin + href)
                href.contains(':') -> null
                else -> walked("$origin${path.substringBeforeLast('/')}/$href")
            }
        }

        private val BROKEN = Regex("[\\s\\\\{}<>|^`\"]")

        // "/a/b/../c/./d" as "/a/c/d".
        private fun walked(url: String): String {
            val (origin, path) = partsOf(url) ?: return url
            val rest = url.removePrefix(origin + path)
            val isPlain = "/." !in path
            if (isPlain) return url

            val walked = mutableListOf<String>()

            path.split('/').forEach { part ->
                when (part) {
                    ".." -> if (walked.size > 1) walked.removeAt(walked.lastIndex)
                    "." -> Unit
                    else -> walked += part
                }
            }

            return origin + walked.joinToString("/") + rest
        }
    }
}
