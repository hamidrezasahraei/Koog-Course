package com.devhelper.switching

import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import ai.koog.prompt.executor.ollama.client.OllamaModels
import com.devhelper.llm.Providers
import kotlinx.coroutines.runBlocking

/**
 * Section 7 — switch the LLM provider mid-conversation WITHOUT losing history.
 *
 * The key is that `Providers.executor` is a single `MultiLLMPromptExecutor` holding BOTH the
 * OpenAI and the Ollama clients. The conversation is just a `Prompt` (a list of messages); we
 * keep appending to it and simply pass a different model on the next call. The executor routes
 * to the right provider based on the model — so turn 1 can be GPT-4o and turn 2 llama3.2 while
 * the model still "remembers" what was said.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.switching.ProviderSwitchAgentKt
 */
fun main() = runBlocking {
    val executor = Providers.executor

    // Turn 1 on OpenAI.
    var conversation = prompt("provider-switch") {
        system("You are Dev Helper. Keep answers to one short sentence.")
        user("My name is Sam and my favorite language is Kotlin. Just acknowledge.")
    }
    val first = executor.execute(conversation, OpenAIModels.Chat.GPT4o)
    println("[OpenAI GPT-4o]   ${first.textContent()}")

    // Switch to Ollama for turn 2, carrying the SAME history forward.
    conversation = prompt(conversation) {
        message(first)                                   // keep the assistant's reply in history
        user("Without me repeating them, what is my name and favorite language?")
    }
    val second = executor.execute(conversation, OllamaModels.Meta.LLAMA_3_2)
    println("[Ollama llama3.2] ${second.textContent()}")
}
