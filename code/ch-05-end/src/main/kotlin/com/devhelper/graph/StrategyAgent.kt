package com.devhelper.graph

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.dsl.builder.strategy
import ai.koog.agents.core.dsl.extension.nodeExecuteTools
import ai.koog.agents.core.dsl.extension.nodeLLMRequest
import ai.koog.agents.core.dsl.extension.nodeLLMSendToolResults
import ai.koog.agents.core.dsl.extension.onTextMessage
import ai.koog.agents.core.dsl.extension.onToolCalls
import ai.koog.agents.core.tools.ToolRegistry
import com.devhelper.llm.Providers
import com.devhelper.tools.DevHelperTools
import kotlinx.coroutines.runBlocking

/**
 * Section 5 — make the agent's control flow EXPLICIT with a graph strategy.
 *
 * In Section 4 the tool-calling loop was implicit. Here we spell it out as nodes and edges
 * so we can insert our own logic — a conditional RETRY when a lookup hits a dead end.
 *
 * IMPORTANT (Koog contract): after tools run, their results MUST be sent back to the model.
 * So `executeTools` always flows into `sendResults`. We make the retry decision AFTER
 * `sendResults`, by inspecting the model's follow-up — never by branching off `executeTools`
 * (that would leave a tool_call unanswered and the LLM API rejects the request).
 *
 * Contrast with the *functional* strategy:
 *   - Functional: one suspend lambda; great for quick, linear logic.
 *   - Graph (this): nodes + typed edges; verbose but inspectable, branchable, reusable.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.graph.StrategyAgentKt
 */
fun main() = runBlocking {
    val devHelperStrategy = strategy<String, String>("dev-helper") {
        // Predefined nodes (delegated via `by`):
        val request by nodeLLMRequest()                 // String        -> Assistant message
        val executeTools by nodeExecuteTools()          // ToolCalls     -> ReceivedToolResults
        val sendResults by nodeLLMSendToolResults()     // ToolResults   -> Assistant message

        edge(nodeStart forwardTo request)

        // Model asked for tools -> run them; answered directly -> finish.
        edge(request forwardTo executeTools onToolCalls { true })
        edge(request forwardTo nodeFinish onTextMessage { true })

        // Tool results ALWAYS go back to the model first (Koog/LLM contract).
        edge(executeTools forwardTo sendResults)

        // After the model has seen the results, three outcomes:
        // 1) it wants more tools -> loop back and run them.
        edge(sendResults forwardTo executeTools onToolCalls { true })

        // 2) it admits it couldn't help (our protocol token) -> retry once with a nudge.
        //    Declared BEFORE the plain-finish edge so it wins on a dead end.
        edge(
            sendResults forwardTo request
                onCondition { assistant -> "NO_ANSWER" in assistant.textContent() }
                transformed {
                    "If a lookup came back empty, say so plainly and answer from what you " +
                        "already know. Do not output NO_ANSWER again."
                }
        )

        // 3) a normal final answer -> finish.
        edge(sendResults forwardTo nodeFinish onTextMessage { true })
    }

    val agent = AIAgent(
        promptExecutor = Providers.executor,
        llmModel = Providers.defaultModel,
        strategy = devHelperStrategy,
        toolRegistry = ToolRegistry { tools(DevHelperTools()) },
        systemPrompt = "You are Dev Helper. Use tools when they help; otherwise answer directly. " +
            "If a tool lookup returns nothing useful and you cannot answer, reply with exactly NO_ANSWER.",
        maxIterations = 10,                              // safety cap on the retry loop
    )

    // A question whose docs DON'T exist exercises the dead-end/retry path.
    // Swap to "What is (12 + 30) * 2, and how many words are in 'graphs make control flow explicit'?"
    // to show the normal happy path finishing directly.
    val answer = agent.run("Look up the docs for 'flux capacitors' and summarize them.")
    println("\nAgent: $answer")
}
