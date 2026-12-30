package app.notekea.feature.clips.domain.section

import app.notekea.core.common.markdown.WebAddress
import app.notekea.feature.clips.domain.article.FetchedPage
import app.notekea.feature.clips.domain.article.PageAddress

data class SectionLinks(
    val prefix: String,
    val urls: List<String>,
    val more: Int,
    val about: Map<String, String> = emptyMap(),
    val rest: List<String> = emptyList(),
    val canGoDeeper: Boolean = false,
    val isUnderPage: Boolean = false,
    val isIndex: Boolean = false
) {
    /**
     * Exception kept: an encyclopedia article without a publication date reads like a manual's page, told apart by
     * folder depth.
     */
    val isOtherSubjects: Boolean
        get() {
            val isOnlyLinked = canGoDeeper && !isUnderPage
            return isOnlyLinked && isFirstFolder(prefix)
        }

    fun everyPage(): SectionLinks = copy(
        urls = urls + rest,
        more = 0,
        rest = emptyList()
    )

    fun most(pages: Int): SectionLinks = copy(
        urls = urls.take(pages),
        more = (urls.size - pages).coerceAtLeast(0),
        rest = urls.drop(pages)
    )

    fun aboutOf(url: String): String = about[url] ?: wordsOf(url)

    fun capped(chosen: List<String>): SectionLinks {
        val kept = chosen.take(MAX_PAGES).toSet()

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

        // Matches `<a>` links only, quoted or not (minified docs write href=assert.html), ending the address at '#'.
        private val HREF = Regex(
            "<a\\b[^>]*?\\bhref\\s*=\\s*(?:\"([^\"#]*)[^\"]*\"|'([^'#]*)[^']*'|([^\\s>#\"']+))",
            RegexOption.IGNORE_CASE
        )

        private val ORIGIN = Regex("^(https?://[^/?#]+)(/[^?#]*)?", RegexOption.IGNORE_CASE)

        private val FILES = Regex(
            "\\.(png|jpe?g|gif|svg|webp|ico|css|js|json|xml|pdf|zip|gz|mp4|mp3|woff2?|ttf)$",
            RegexOption.IGNORE_CASE
        )

        // Exceptions, since a link doesn't say what it serves: wiki pages ("Special:Random") and feeds or APIs.
        private val NAMESPACE = Regex("(^|/)[A-Z][A-Za-z_]*:")

        private val MACHINE = Regex(
            "/(feed|wp-json|wp-includes|wp-content|wp-admin|xmlrpc\\.php|cdn-cgi)(/|$)|\\.php$",
            RegexOption.IGNORE_CASE
        )

        const val MAX_DEPTH = 3

        private fun isFirstFolder(prefix: String): Boolean {
            val folders = prefix
                .substringAfter(delimiter = "://")
                .trim('/')
                .count { it == '/' }

            return folders <= 1
        }

        const val MAX_DEEP_PAGES = 150

        const val FULL_DEPTH = 8
        const val MAX_FULL_PAGES = 1_000

        fun newUnder(prefix: String, page: FetchedPage, known: Collection<String>): List<String> {
            val (origin, _) = partsOf(prefix) ?: return emptyList()
            val folder = prefix.removePrefix(origin)

            val knownKeys = known.map { keyOf(it, origin) }.toSet()

            return pagesAt(origin, linksIn(page = page))
                .filter {
                    val key = keyOf(it, origin)
                    key.startsWith(folder) && key !in knownKeys
                }
        }

        fun linksIn(page: FetchedPage): List<String> {
            val (origin, path) = partsOf(page.url) ?: return emptyList()

            return HREF
                .findAll(input = page.html)
                .mapNotNull { match ->
                    // An empty href="" must not stop the search (docs.python.org has one).
                    match
                        .groupValues
                        .drop(n = 1)
                        .firstOrNull { it.isNotEmpty() }
                        ?.trim()
                }.mapNotNull { resolved(it, origin, path) }
                .toList()
        }

        fun within(
            url: String,
            candidates: List<String>,
            linked: List<String>? = null
        ): SectionLinks {
            val (origin, path) = partsOf(url) ?: return none(url)
            val self = normalized(path)

            val pages = pagesAt(origin, candidates)
                .filter {
                    keyOf(url = it, origin = origin) != self
                }

            val keys = pages.map { keyOf(it, origin) }

            val own = "$self/"
            val parent = self.substringBeforeLast(delimiter = '/') + "/"
            val folder = if (keys.any { it.startsWith(own) }) own else parent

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

        private fun pagesAt(origin: String, candidates: List<String>): List<String> = candidates
            .map { WebAddress.withoutFragment(it.substringBefore('?')) }
            .filter {
                it.startsWith(origin) && isPage(it)
            }.distinctBy { keyOf(it, origin) }

        private fun isPage(url: String): Boolean {
            // Wiki namespaces match only in the path, capitalized, so ports ("x.com:8443") and "locations:list" methods
            // pass.
            val path = url
                .substringAfter(delimiter = "://")
                .substringAfter('/', "")

            val isNamespace = NAMESPACE.containsMatchIn(path)

            return !isNamespace &&
                !FILES.containsMatchIn(url) &&
                !MACHINE.containsMatchIn(url)
        }

        /**
         * A folder opening on its own page ("/docs" reaching "/docs/home.html") is the section; a site root names none.
         */
        fun placeOf(asked: String, reached: String): String {
            val folder = asked.trimEnd('/') + "/"
            val isFolder = partsOf(asked)
                ?.second
                ?.trim('/')
                .orEmpty()
                .isNotEmpty()
            return if (isFolder && reached.startsWith(folder)) asked else reached
        }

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

        private fun keyOf(url: String, origin: String): String = normalized(url.removePrefix(origin))

        private fun normalized(path: String): String = PageAddress.keyOf(path, true)

        private fun none(prefix: String) = SectionLinks(
            prefix,
            emptyList(),
            0
        )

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
