package com.devhelper.tools.agent

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import com.devhelper.llm.Providers
import com.devhelper.tools.DevHelperTools
import kotlinx.coroutines.runBlocking

/**
 * Section 4 — give the agent tools and watch it pick the right ones.
 *
 * We register the whole [DevHelperTools] set into a [ToolRegistry] and hand it to the agent.
 * The single question below needs TWO different tools (calculator + wordCount); the model
 * decides which to call and with what arguments.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.tools.agent.ToolAgentKt
 */
fun main() = runBlocking {
    val registry = ToolRegistry {
        tools(DevHelperTools())   // registers every @Tool method in the set
    }

    val agent = AIAgent(
        promptExecutor = Providers.executor,         // multi-provider executor (Section 4)
        llmModel = Providers.defaultModel,           // switch provider in Providers.kt
        systemPrompt = "You are Dev Helper. Prefer calling a tool over guessing numbers or counts.",
        toolRegistry = registry,
    )

    val answer = agent.run(
        "What is 18 * 7, and how many words are in the phrase 'Koog makes agents easy'?"
    )
    println("\nAgent: $answer")
}
