package com.devhelper.eval

import com.devhelper.server.buildDevHelperAgent
import kotlinx.coroutines.runBlocking

/**
 * Section 8 — a tiny evaluation harness.
 *
 * Runs three fixed prompts through the agent and checks each answer for an expected substring,
 * printing PASS/FAIL and a final score. This is the seed of a regression test for prompt/agent
 * changes — extend it with more cases as the agent grows.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.eval.EvalScriptKt
 */
private val cases = listOf(
    "What is 6 * 7? Answer with just the number." to "42",
    "How many words are in the phrase 'hello brave new world'? Use a tool." to "4",
    "In one word, what language is this course about?" to "Kotlin",
)

fun main() = runBlocking {
    val agent = buildDevHelperAgent()
    var passed = 0

    for ((prompt, expected) in cases) {
        val output = runCatching { agent.run(prompt) }.getOrElse { "ERROR: ${it.message}" }
        val ok = output.contains(expected, ignoreCase = true)
        if (ok) passed++
        println("[${if (ok) "PASS" else "FAIL"}] expected ~\"$expected\"  |  got: ${output.take(80)}")
    }

    println("\n$passed/${cases.size} cases passed")
    if (passed != cases.size) println("(Some failed — review the prompts or the model output.)")
}
