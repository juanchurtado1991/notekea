package app.notekea.feature.ai.data

import app.notekea.core.llm.data.LlamaParameters
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.feature.ai.domain.ModelSetup
import net.ladenthin.llama.args.LoadMode
import net.ladenthin.llama.parameters.InferenceParameters
import net.ladenthin.llama.parameters.ModelParameters
import net.ladenthin.llama.value.ChatMessage as LlamaMessage

internal object ChatParameters {
    const val RERANKER_CONTEXT = 4_096

    fun chatOf(setup: ModelSetup): ModelParameters = LlamaParameters
        .of(modelPath = setup.modelPath, isOnGpu = setup.onGpu)
        .setParallel(setup.slots)
        .setCtxSize(setup.contextTokens * setup.slots)
        .setKvUnified(true)
        .setGpuLayers(gpuLayersOf(setup))
        .setLoadMode(loadModeOf(setup))

    fun rerankerOf(setup: ModelSetup): ModelParameters = LlamaParameters
        .of(modelPath = setup.rerankerPath, isOnGpu = setup.onGpu)
        .enableReranking()
        .setCtxSize(RERANKER_CONTEXT)
        .setBatchSize(RERANKER_CONTEXT)
        .setUbatchSize(RERANKER_CONTEXT)
        .setGpuLayers(if (setup.onGpu) ALL_LAYERS else 0)
        .setLoadMode(loadModeOf(setup))

    fun inferenceOf(messages: List<ChatMessage>, options: GenerationOptions): InferenceParameters {
        val parameters = InferenceParameters("")
            .withMessages(
                messages.map {
                    LlamaMessage(it.role.name.lowercase(), it.text)
                }
            ).withNPredict(options.maxTokens)
            .withTemperature(options.temperature)
            .withSeed(options.seed)
            .withChatTemplateKwargs(mapOf(THINKING_KEY to THINKING_OFF))
            .withReasoningBudgetTokens(0)

        return options.jsonSchema?.let { parameters.withJsonSchema(it) } ?: parameters
    }

    private fun loadModeOf(setup: ModelSetup): LoadMode = if (setup.onGpu) {
        LoadMode.AUTO
    } else {
        LoadMode.NONE
    }

    private fun gpuLayersOf(setup: ModelSetup): Int = when {
        !setup.onGpu -> {
            0
        }

        setup.gpuShare >= 1f -> {
            ALL_LAYERS
        }

        else -> {
            GgufLayers.of(setup.modelPath)?.let {
                (it * setup.gpuShare).toInt()
            } ?: ALL_LAYERS
        }
    }

    private const val ALL_LAYERS = -1
    private const val THINKING_KEY = "enable_thinking"
    private const val THINKING_OFF = "false"
}
