package app.notekea.ai.data

import app.notekea.ai.domain.ModelSetup
import app.notekea.core.data.LlamaParameters
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import net.ladenthin.llama.args.LoadMode
import net.ladenthin.llama.parameters.InferenceParameters
import net.ladenthin.llama.parameters.ModelParameters
import net.ladenthin.llama.value.ChatMessage as LlamaMessage

/** How [LlamaLlmEngine] loads the chat model and the reranker of a [ModelSetup], and asks the chat model. */
internal object ChatParameters {
    /** The reranker's context, its batch whole. */
    const val RERANKER_CONTEXT = 4_096

    /**
     * The slots share one context (2026-11-14, `docs/agent-loop.md`, step 0): a lone call may use it whole, and
     * [TokenRoom] keeps the calls side by side within it. The CPU reads the weights without mmap.
     */
    fun chatOf(setup: ModelSetup): ModelParameters = LlamaParameters
        .of(modelPath = setup.modelPath, isOnGpu = setup.onGpu)
        .setParallel(setup.slots)
        .setCtxSize(setup.contextTokens * setup.slots)
        .setKvUnified(true)
        .setGpuLayers(gpuLayersOf(setup = setup))
        .setLoadMode(loadModeOf(setup = setup))

    fun rerankerOf(setup: ModelSetup): ModelParameters = LlamaParameters
        .of(modelPath = setup.rerankerPath, isOnGpu = setup.onGpu)
        .enableReranking()
        .setCtxSize(RERANKER_CONTEXT)
        .setBatchSize(RERANKER_CONTEXT)
        .setUbatchSize(RERANKER_CONTEXT)
        .setGpuLayers(if (setup.onGpu) ALL_LAYERS else 0)
        .setLoadMode(loadModeOf(setup = setup))

    /** The chat model can think before it answers, unless told not to: the answers here need no thinking (3.0). */
    fun inferenceOf(messages: List<ChatMessage>, options: GenerationOptions): InferenceParameters {
        val parameters = InferenceParameters("")
            .withMessages(
                messages.map {
                    LlamaMessage(
                        it.role.name.lowercase(),
                        it.text
                    )
                }
            )
            .withNPredict(options.maxTokens)
            .withTemperature(options.temperature)
            .withSeed(options.seed)
            .withChatTemplateKwargs(mapOf(THINKING_KEY to THINKING_OFF))
            .withReasoningBudgetTokens(0)

        return options.jsonSchema?.let { parameters.withJsonSchema(it) } ?: parameters
    }

    // On the CPU the weights are read without mmap (3.0: 24–31 % less memory).
    private fun loadModeOf(setup: ModelSetup): LoadMode = if (setup.onGpu) {
        LoadMode.AUTO
    } else {
        LoadMode.NONE
    }

    // Every layer when the GPU holds the model, else its share of them, the others on the CPU.
    private fun gpuLayersOf(setup: ModelSetup): Int = when {
        !setup.onGpu -> {
            0
        }

        setup.gpuShare >= 1f -> {
            ALL_LAYERS
        }

        else -> {
            GgufLayers.of(path = setup.modelPath)?.let {
                (it * setup.gpuShare).toInt()
            } ?: ALL_LAYERS
        }
    }

    private const val ALL_LAYERS = -1
    private const val THINKING_KEY = "enable_thinking"
    private const val THINKING_OFF = "false"
}
