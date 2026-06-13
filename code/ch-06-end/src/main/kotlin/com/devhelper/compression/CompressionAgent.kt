package com.devhelper.compression

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.dsl.builder.strategy
import ai.koog.agents.core.dsl.extension.HistoryCompressionStrategy
import ai.koog.agents.core.dsl.extension.nodeLLMCompressHistory
import ai.koog.agents.core.dsl.extension.nodeLLMRequest
import ai.koog.agents.core.dsl.extension.onTextMessage
import ai.koog.prompt.message.Message
import com.devhelper.llm.Providers
import kotlinx.coroutines.runBlocking

/**
 * Section 6 — history compression to keep long conversations within the context window.
 *
 * `nodeLLMCompressHistory` replaces the running message history with a shorter summary so the
 * prompt stays small (and cheap) over long sessions. Strategies include `WholeHistory`,
 * `FromLastNMessages(n)`, and `FromTimestamp(...)`. In production you gate this on a token/size
 * threshold (a conditional edge); here we keep the graph linear to show the node clearly.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.compression.CompressionAgentKt
 */
fun main() = runBlocking {
    val strategy = strategy<String, String>("compress-demo") {
        val ask by nodeLLMRequest()
        // Summarize the whole history after answering. (T flows through unchanged.)
        val compress by nodeLLMCompressHistory<Message.Assistant>(
            strategy = HistoryCompressionStrategy.WholeHistory,
        )

        edge(nodeStart forwardTo ask)
        edge(ask forwardTo compress)
        edge(compress forwardTo nodeFinish onTextMessage { true })
    }

    val agent = AIAgent(
        promptExecutor = Providers.executor,
        llmModel = Providers.defaultModel,
        strategy = strategy,
        systemPrompt = "You are Dev Helper, a concise assistant for software developers.",
    )

    val answer = agent.run("Summarize what makes a good code review in two sentences.")
    println(answer)
    println("\n(History was compressed after the turn — handy across many turns.)")
}
