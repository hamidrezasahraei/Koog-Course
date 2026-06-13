package com.devhelper.tools.streaming

import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.streaming.filterTextOnly
import com.devhelper.llm.Providers
import kotlinx.coroutines.runBlocking

/**
 * Section 4 — stream tokens to stdout instead of waiting for the whole answer.
 *
 * `executor.executeStreaming(prompt, model)` returns a Flow<StreamFrame>. The
 * `filterTextOnly()` helper keeps just the text deltas, which we print as they arrive.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.tools.streaming.StreamingAgentKt
 */
fun main() = runBlocking {
    val prompt = prompt("stream-demo") {
        system("You are Dev Helper, a concise assistant for software developers.")
        user("Explain what a Kotlin coroutine is in about three sentences.")
    }

    print("Streaming: ")
    Providers.executor
        .executeStreaming(prompt, Providers.defaultModel)
        .filterTextOnly()                       // Flow<StreamFrame> -> Flow<String>
        .collect { chunk ->
            print(chunk)                        // tokens appear live
            System.out.flush()
        }
    println()
}
