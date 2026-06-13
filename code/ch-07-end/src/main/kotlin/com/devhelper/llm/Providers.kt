package com.devhelper.llm

import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import ai.koog.prompt.executor.clients.retry.RetryingLLMClient
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.ollama.client.OllamaClient
import ai.koog.prompt.executor.ollama.client.OllamaModels
import ai.koog.prompt.llm.LLModel

/**
 * Section 4 — central place for "which LLM are we talking to?".
 *
 * From here on, agents build their executor through this multi-provider executor. It holds
 * BOTH an OpenAI client and an Ollama client; the agent routes to the right one based on the
 * model's provider. That makes switching providers a literal one-line change ([defaultModel]),
 * which is exactly what we demo on camera in later sections.
 */
object Providers {

    private val openAiKey: String
        get() = System.getenv("OPENAI_API_KEY") ?: ""

    /**
     * One executor, multiple providers. `MultiLLMPromptExecutor(vararg LLMClient)` — each
     * client already knows its provider, so the agent dispatches by the chosen model.
     *
     * The OpenAI client is wrapped in [RetryingLLMClient], which transparently retries transient
     * failures (timeouts, 429/5xx) with backoff — default `RetryConfig.DEFAULT` (3 attempts).
     * Every agent built from this executor inherits that resilience for free.
     */
    val executor: MultiLLMPromptExecutor by lazy {
        MultiLLMPromptExecutor(
            RetryingLLMClient(OpenAILLMClient(openAiKey)),   // cloud + auto-retry (needs OPENAI_API_KEY)
            OllamaClient(),                                  // free local (needs `ollama serve`)
        )
    }

    /**
     * THE one-line switch. Comment this and uncomment the Ollama line to run everything
     * locally for free — no other code changes.
     */
    val defaultModel: LLModel = OpenAIModels.Chat.GPT4o
    // val defaultModel: LLModel = OllamaModels.Meta.LLAMA_3_2
}
