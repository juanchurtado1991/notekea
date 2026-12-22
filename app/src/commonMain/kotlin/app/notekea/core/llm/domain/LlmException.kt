package app.notekea.core.llm.domain

class LlmException(val error: LlmError) : Exception(error.toString())
