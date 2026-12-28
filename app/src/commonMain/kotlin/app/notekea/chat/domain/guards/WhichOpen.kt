package app.notekea.chat.domain.guards

import app.notekea.chat.domain.turn.Chosen

/** What the person is asked to choose between: what each option stands for, and whether more fit ([isCut]). */
internal class WhichOpen(val choices: Map<String, Chosen>, val isCut: Boolean)
