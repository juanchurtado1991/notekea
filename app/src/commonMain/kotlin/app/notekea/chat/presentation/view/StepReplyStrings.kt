package app.notekea.chat.presentation.view

import app.notekea.resources.Res
import app.notekea.resources.chat_agent_change
import app.notekea.resources.chat_agent_change_es
import app.notekea.resources.chat_agent_look
import app.notekea.resources.chat_agent_look_es
import app.notekea.resources.chat_agent_worked
import app.notekea.resources.chat_agent_worked_es
import app.notekea.resources.chat_goal_app
import app.notekea.resources.chat_goal_app_es
import app.notekea.resources.chat_goal_cards
import app.notekea.resources.chat_goal_cards_es
import app.notekea.resources.chat_goal_chart
import app.notekea.resources.chat_goal_chart_es
import app.notekea.resources.chat_goal_look
import app.notekea.resources.chat_goal_look_es
import app.notekea.resources.chat_goal_organize
import app.notekea.resources.chat_goal_organize_es
import app.notekea.resources.chat_goal_steps
import app.notekea.resources.chat_goal_steps_es
import app.notekea.resources.chat_goal_steps_hidden
import app.notekea.resources.chat_goal_steps_hidden_es
import app.notekea.resources.chat_goal_steps_shown
import app.notekea.resources.chat_goal_steps_shown_es
import app.notekea.resources.chat_goal_web
import app.notekea.resources.chat_goal_web_es
import app.notekea.resources.chat_goal_write
import app.notekea.resources.chat_goal_write_es
import org.jetbrains.compose.resources.StringResource

// The folded steps of a turn in Spanish: its goal, how many steps, and the moves named by what they do.
internal val STEPS_SPANISH: Map<StringResource, StringResource> = mapOf(
    Res.string.chat_goal_steps_shown to Res.string.chat_goal_steps_shown_es,
    Res.string.chat_goal_steps_hidden to Res.string.chat_goal_steps_hidden_es,
    Res.string.chat_agent_change to Res.string.chat_agent_change_es,
    Res.string.chat_agent_look to Res.string.chat_agent_look_es,
    Res.string.chat_agent_worked to Res.string.chat_agent_worked_es,
    Res.string.chat_goal_look to Res.string.chat_goal_look_es,
    Res.string.chat_goal_write to Res.string.chat_goal_write_es,
    Res.string.chat_goal_cards to Res.string.chat_goal_cards_es,
    Res.string.chat_goal_chart to Res.string.chat_goal_chart_es,
    Res.string.chat_goal_organize to Res.string.chat_goal_organize_es,
    Res.string.chat_goal_web to Res.string.chat_goal_web_es,
    Res.string.chat_goal_app to Res.string.chat_goal_app_es,
    Res.string.chat_goal_steps to Res.string.chat_goal_steps_es
)
