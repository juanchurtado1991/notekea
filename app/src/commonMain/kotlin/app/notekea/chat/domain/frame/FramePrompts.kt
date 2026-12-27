package app.notekea.chat.domain.frame

/** What the frame's model is told for each question of [FrameQuestions]. */
internal object FramePrompts {
    const val NOT_SAID = "not said"
    const val YES = "yes"
    const val NO = "no"
    const val ITEM = "item"
    const val NOTE = "note"
    const val NEW = "new"
    const val NONE = "none"

    const val COUNT =
        """You read a request made to a notes app and say how many things in the person's notes it is about. You
are not shown the notes: judge by the request's words. Reply with JSON:
- count: "one" when it is about one thing: one note, one person, one entry ("Laura's phone", "the budget", "my
  goals", "move the appointment to 11:00", "this note", "what did Ana lend me"). "several" when it names more
  than one thing ("both budgets", "my two budgets", "Ana and Luis", "compare the Lisbon and Porto trips").
  "every" when it is about every note or entry a condition picks out ("all clients with an unpaid invoice", "my
  recipes", "the notes tagged travel", "every open task"). "none" when it is about no particular note (write a
  new note from nothing, a question about the app or the world).
- words: the shortest words of the request that name the one thing, copied as written: a person, a note, a place, an
  order. Never the verb, what is asked about it, or a value it is given. "what's Laura's phone" -> "Laura". "how much
  do I pay Ana a day" -> "Ana". "how much of the garden budget is left" -> "the garden budget". "move the appointment
  with Pau to 11:00" -> "the appointment with Pau". For "every", the words that pick the notes out, with each condition
  they give, a date, a month, a tag or a folder: "what did I spend on trips in 2025" -> "trips in 2025".
- which: what else the request says to tell it from another of the same name, copied as written, or "": "what did
  Tomás, the one from the chess club, say about the hall" -> "the one from the chess club". Never what is asked about
  it: "what's Laura's phone" -> "".
- thing: "new" when the request adds to a note something not yet written in it: a task, a reminder, a line, a row,
  an entry ("add a task to my recipe", "add Ana to Contactos", "log today's run", "add 45 for bags to the budget").
  "item" when it changes or asks about one line already written inside a note (an appointment moved, an order
  cancelled, a row or a payment marked, a task done). "note" when it is a whole note, a person or a document, and
  always when the request tags, links, renames or moves the note, reorders or sorts its lines, or sets a property of
  it ("tag my sleep log", "link the trip with its budget", "sort my shopping list by aisle")."""

    // Measured as it is with the 12B, its examples as turns, against the same with them inside (docs/HANDOFF.md).
    const val CALLED =
        """You are given a request made to a notes app, and the words of it that name its thing. Write those words
again, whole, without the ones that only say it is a note, in any language. Every other word stays: a budget, a list, a
plan or a recipe is what the thing is, no word for a note. Write "" when the request only points at the note, the one
open or just talked about, and gives no name for it. Reply with JSON: named, the words that are left."""

    /** Requests with their words for the thing, and what [CALLED] leaves of them. */
    val CALLED_EXAMPLES = listOf(
        Triple("tag the attic note", "the attic note", "the attic"),
        Triple("aggiungi una riga alla nota di Marco", "la nota di Marco", "Marco"),
        Triple("add 20 to the holiday budget", "the holiday budget", "the holiday budget"),
        Triple("link this note with the trip", "this note", "")
    )

    const val PICK =
        """A request made to a notes app is about one thing in the person's notes. Reply with JSON, pick: the note
below (N1, N2…) it is about, or "$NOT_SAID" when none of them is."""

    const val NAMED =
        """A person has names of their own for some of their notes. You read a request they make to a notes app and
say which of those names it says. Reply with JSON, name: the number of the name the request says, as it is written or
with other small words or endings ("my garden budget" says "the garden budget"); or "$NONE" when it says none of
them, or tells its thing from the one named ("the trip budget" and "the other budget" do not say "the budget")."""

    const val MEETS =
        """A request made to a notes app changes every note that meets what it says: the clients who owe, the
recipes with no meat; or it asks about every such note, the meetings of October. You are shown one note, its name
and its text. Say "yes" when the note meets what the request says, as far as its text shows. Say "no" when its
text says otherwise, or says nothing of it. The person's memory, when shown, says what their words mean. Reply with JSON: meets, "yes" or "no"."""

    const val LANGUAGES =
        """You are shown a person's note and a request they made about it. Say the language each is written in, by its
name in English ("Spanish"). Judge by its own words, never by the names of people, places or dishes in it. Reply with
JSON: note, the note's language; request, the request's language."""

    const val FORMS =
        """You are given words from a notes app, numbered, some with the text they stand in. Write each in its basic form,
in its own language: a noun in the singular, in the case that names it; an adjective or a participle in the masculine
singular, or as a dictionary lists it; a verb in the infinitive. Of the name of a person write the name itself, without
an ending of possession or of case, and never the name of another person, though it is like it: a woman's name stays a
woman's, a man's stays a man's. A word already in its basic form is written as it is. Never translate, nor write a word
of another meaning. "melons" -> "melon", "Ottos" in "Ottos Rad" -> "Otto", "Juana" -> "Juana". Reply with JSON: for the
number of each word, its basic form alone."""

    const val TRANSLATE =
        """Translate a request made to a notes app, and the words of it that name its thing, into the language you
are told. Translate the title of a task or an entry too; keep only the names of people, codes, figures and dates.
Into English, "sposta comprare il pane da Rosa al 12", words "comprare il pane" -> request "move buying the bread at
Rosa's to the 12th", words "buying the bread". Reply with JSON: request, the whole request translated; words, its
words translated."""

    const val SEVERAL =
        """A request made to a notes app is about several things it names. You are shown the notes it may be about
(N1, N2…). Reply with JSON: picks, every shown note the request names or means, and no other."""
}
