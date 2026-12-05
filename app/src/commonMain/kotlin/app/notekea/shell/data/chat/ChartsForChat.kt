package app.notekea.shell.data.chat

import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartScript
import app.notekea.chat.domain.plan.ChartMaker

/** The chat's [ChartMaker], made of the charts feature: the script laid out, written as JSON Canvas. */
class ChartsForChat(private val codec: ChartCodec) : ChartMaker {
    override fun fileOf(script: String): String? = ChartScript.chartOf(script = script)?.let {
        codec.write(chart = it)
    }
}
