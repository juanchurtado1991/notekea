package app.notekea.query.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What the model is given to turn a request in plain words into a query: the vault's properties with what they hold,
 * its folders and tags, today's date and the request; the reply is JSON shaped by [SCHEMA].
 */
object QueryPrompt {
    private val CONDITIONS = QueryCondition.entries.joinToString(",") { "\"${it.written}\"" }

    val SCHEMA = "{\"type\":\"object\",\"properties\":{\"filters\":{\"type\":\"array\",\"maxItems\":5,\"items\":" +
        "{\"type\":\"object\",\"properties\":{\"property\":{\"type\":\"string\"},\"condition\":{\"type\":" +
        "\"string\",\"enum\":[$CONDITIONS]},\"value\":{\"type\":\"string\"}},\"required\":[\"property\"," +
        "\"condition\",\"value\"]}},\"sort\":{\"type\":\"string\"},\"descending\":{\"type\":\"boolean\"}}," +
        "\"required\":[\"filters\"]}"

    private const val INSTRUCTIONS =
        """You turn a request for notes into a query of their properties, as JSON.
Each filter has a property (one of the vault's, or "" for "in folder" and "has tag"), a condition and a value.
Conditions: is, contains, more than, less than, at least, at most (numbers), before, after (dates YYYY-MM-DD),
is empty (value ""), in folder (value: a folder), has tag (value: a tag without #). A note that has a property,
whatever its value, is "is" with the value ""; one that lacks it, or "no X", "without X", is "is empty". "4 or more" is
"at least 4", and "more than 4" leaves 4 out. "before" and "after" leave their day out: "in 2026" is after 2025-12-31
and before 2027-01-01. A checkbox is "true" or "false": notes said to be what its name says are "true".
"sort" names a property to order by ("" for none), "descending" true for the highest first. Use only the properties,
folders and tags listed, never others (there is no property "title" or "name" unless listed); a word that names a
note or a topic is not a filter. The request may be in another language than the vault: match its words to them by
meaning (what the notes are is a folder or a tag, how good they are is the number that scores them, whether something
was done is a checkbox).
When no listed property means what the request names, write the request's word as the property, never another one.
Examples, for a vault with a folder F, a number N, a checkbox C and two more properties, A and B:
"F with more than 3 N" -> {"filters":[{"property":"","condition":"in folder","value":"F"},
{"property":"N","condition":"more than","value":"3"}]}
"how many F are C" -> {"filters":[{"property":"","condition":"in folder","value":"F"},
{"property":"C","condition":"is","value":"true"}]}
"the F with the best N" -> {"filters":[{"property":"","condition":"in folder","value":"F"}],"sort":"N",
"descending":true}
"F with an A but no B" -> {"filters":[{"property":"","condition":"in folder","value":"F"},
{"property":"A","condition":"is","value":""},{"property":"B","condition":"is empty","value":""}]}
"notes by X", with no property for X -> {"filters":[],"sort":"X"}"""

    fun messages(request: String, catalog: QueryCatalog, today: String): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.SYSTEM, INSTRUCTIONS),
        ChatMessage(
            ChatRole.USER,
            "Today: $today\nProperties: " +
                catalog.keys.joinToString { "${it.name} (${it.kind.name.lowercase()})" } +
                "\nFolders: ${catalog.folders.joinToString()}" +
                "\nTags: ${catalog.tags.joinToString()}\n\nRequest: $request"
        )
    )
}
