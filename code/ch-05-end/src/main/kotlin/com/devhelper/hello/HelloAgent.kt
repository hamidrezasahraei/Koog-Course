package com.devhelper.hello

import ai.koog.agents.core.agent.AIAgent
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import ai.koog.prompt.executor.llms.all.simpleOpenAIExecutor
import kotlinx.coroutines.runBlocking

/**
 * Section 2 — your first Koog agent (OpenAI / GPT-4o).
 *
 * The whole agent is just a few meaningful lines: pick an executor (who talks to the LLM),
 * give it a system prompt (its persona), pick a model, then call run().
 *
 * Each runnable example lives in its own package so every file can have its own main():
 *   ./gradlew run -PmainClass=com.devhelper.hello.HelloAgentKt
 */
fun main() = runBlocking {
    val apiKey = System.getenv("OPENAI_API_KEY")
        ?: error("Set OPENAI_API_KEY in your environment before running HelloAgent.")

    // API note: `simpleOpenAIExecutor` lives in `ai.koog:prompt-executor-llms-all`, which in
    // 1.0.0 ships in Koog's beta stream (pinned via `koogBeta` in the version catalog). It
    // returns a ready MultiLLMPromptExecutor. The AIAgent constructor param is `promptExecutor`.
    val agent = AIAgent(
        promptExecutor = simpleOpenAIExecutor(apiKey),
        systemPrompt = "You are Dev Helper, a concise assistant for software developers.",
        llmModel = OpenAIModels.Chat.GPT4o,
    )

    val answer = agent.run("In one sentence, what is the Koog framework?")
    println(answer)
}
