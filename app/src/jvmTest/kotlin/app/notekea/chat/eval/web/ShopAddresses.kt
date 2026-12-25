package app.notekea.chat.eval.web

import app.notekea.chat.domain.prompt.AnswerLinks

// How the shops' judge reads an address, kept as it was when the app read them so: the app's reading may change, what
// the judge takes for a page may not.
private val JUDGED = Regex("https?://[^\\s)\\]>\"']+")

/** The addresses of an answer, for [WebShopJudgeChatModelTest]. */
internal val AnswerLinks.ADDRESS: Regex get() = JUDGED
