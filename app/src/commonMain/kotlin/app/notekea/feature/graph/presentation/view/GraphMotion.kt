package app.notekea.feature.graph.presentation.view

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.geometry.Offset
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.graph.presentation.model.GraphDot

internal class GraphMotion private constructor(
    private val dots: List<GraphDot>,
    private val starts: Map<RelativePath, Offset>,
    val leaving: List<GraphDot>,
    private val origin: Offset?
) {
    val progress = Animatable(if (origin == null) 1f else 0f)

    val fade: Float
        get() = 1f - progress.value

    fun placeOf(dot: GraphDot): Offset {
        val target = Offset(dot.x, dot.y)
        val start = starts[dot.path] ?: origin ?: target
        return start + (target - start) * progress.value
    }

    companion object {
        fun after(
            dots: List<GraphDot>,
            previous: GraphMotion?,
            center: RelativePath?
        ): GraphMotion {
            val paths = dots.mapTo(HashSet()) { it.path }

            val starts = previous
                ?.run {
                    this.dots.associate {
                        it.path to placeOf(it)
                    }
                }.orEmpty()

            return GraphMotion(
                dots,
                starts,
                previous?.dots.orEmpty().filter {
                    it.path !in paths
                },
                previous?.let {
                    starts[center] ?: Offset.Zero
                }
            )
        }
    }
}
