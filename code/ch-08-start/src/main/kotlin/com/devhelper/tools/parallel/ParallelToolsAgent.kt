package com.devhelper.tools.parallel

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import com.devhelper.llm.Providers
import com.devhelper.tools.DevHelperTools
import kotlinx.coroutines.runBlocking

/**
 * Section 4 — parallel tool calls.
 *
 * When the model emits several INDEPENDENT tool calls in one turn, Koog executes them
 * concurrently rather than one-by-one. The prompt below deliberately asks for three things
 * at once; watch the `[tool] ... on <thread>` lines from DevHelperTools interleave — that's
 * the parallelism. (With a single sequential executor they'd print strictly in order.)
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.tools.parallel.ParallelToolsAgentKt
 */
fun main() = runBlocking {
    val agent = AIAgent(
        promptExecutor = Providers.executor,
        llmModel = Providers.defaultModel,
        systemPrompt = "You are Dev Helper. Use the available tools to answer each part.",
        toolRegistry = ToolRegistry { tools(DevHelperTools()) },
    )

    val answer = agent.run(
        """
        Answer all three at once:
        1) compute 123 * 9
        2) count the words in 'agents are just loops over an LLM'
        3) look up docs for 'kotlin coroutines'
        """.trimIndent()
    )
    println("\nAgent: $answer")
}
