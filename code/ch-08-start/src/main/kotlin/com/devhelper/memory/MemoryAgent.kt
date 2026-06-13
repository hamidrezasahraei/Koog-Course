package com.devhelper.memory

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import com.devhelper.llm.Providers
import kotlinx.coroutines.runBlocking

/**
 * Section 6 — cross-session memory in action.
 *
 * FIRST run: the agent stores a fact (rememberFact) and confirms it.
 * SECOND run: pass the argument "recall" and the agent reads the fact back from the file,
 * proving the memory survived the process restart.
 *
 *   ./gradlew run -PmainClass=com.devhelper.memory.MemoryAgentKt                 (store)
 *   ./gradlew run -PmainClass=com.devhelper.memory.MemoryAgentKt --args="recall" (recall)
 */
fun main(args: Array<String>) = runBlocking {
    val agent = AIAgent(
        promptExecutor = Providers.executor,
        llmModel = Providers.defaultModel,
        systemPrompt = "You are Dev Helper. Use rememberFact to save durable facts about the " +
            "user and recallFacts to retrieve them.",
        toolRegistry = ToolRegistry { tools(MemoryTools()) },
    )

    val prompt = if (args.firstOrNull() == "recall") {
        "What do you remember about me?"
    } else {
        "Please remember that I prefer Kotlin over Java, then confirm what you saved."
    }

    println(agent.run(prompt))
}
