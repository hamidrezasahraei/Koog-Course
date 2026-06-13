package com.devhelper.local

import ai.koog.agents.core.agent.AIAgent
import ai.koog.prompt.executor.llms.all.simpleOllamaAIExecutor
import ai.koog.prompt.executor.ollama.client.OllamaModels
import kotlinx.coroutines.runBlocking

/**
 * Section 2 — the exact same agent, but running 100% locally and FREE via Ollama.
 *
 * Only two lines change vs. HelloAgent: the executor (simpleOllamaAIExecutor) and the model.
 * No API key needed. Prereq: install Ollama, `ollama pull llama3.2`, ensure `ollama serve` is up.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.local.LocalAgentKt
 */
fun main() = runBlocking {
    // simpleOllamaAIExecutor() targets a local Ollama server (http://localhost:11434 by default).
    val agent = AIAgent(
        promptExecutor = simpleOllamaAIExecutor(),
        systemPrompt = "You are Dev Helper, a concise assistant for software developers.",
        llmModel = OllamaModels.Meta.LLAMA_3_2,                        // free local model
    )

    val answer = agent.run("In one sentence, what is the Koog framework?")
    println(answer)
}
