package com.devhelper.structured

import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import ai.koog.prompt.executor.llms.all.simpleOpenAIExecutor
import ai.koog.prompt.executor.model.StructureFixingParser
import ai.koog.prompt.executor.model.executeStructured
import ai.koog.prompt.params.LLMParams
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable

/**
 * Section 3 — typed, structured output instead of a raw String.
 *
 * Instead of `agent.run(...)` returning text, we ask the LLM to fill in a Kotlin data
 * class. Koog generates a JSON schema from the @Serializable type, asks the model for JSON,
 * and parses it back into the type. If the model returns slightly-malformed JSON, the
 * `StructureFixingParser` re-prompts the model to repair it (our retry safety net).
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.structured.StructuredAgentKt
 */

/** The shape we want back. @LLMDescription-free here; field names guide the model. */
@Serializable
data class CodeExplanation(
    val summary: String,
    val language: String,
    val gotchas: List<String>,
)

fun main() = runBlocking {
    val apiKey = System.getenv("OPENAI_API_KEY")
        ?: error("Set OPENAI_API_KEY in your environment before running StructuredAgent.")

    val executor = simpleOpenAIExecutor(apiKey)

    // System prompt + temperature are configured on the prompt via LLMParams. Low
    // temperature => more deterministic, which is what we want for structured extraction.
    val prompt = prompt("explain-code", LLMParams(temperature = 0.2)) {
        system("You are Dev Helper. Explain code precisely for an intermediate developer.")
        user(
            """
            Explain this Kotlin snippet:

            val nums = listOf(1, 2, 3)
            val doubled = nums.map { it * 2 }
            """.trimIndent()
        )
    }

    // API note: structured output is exposed as `PromptExecutor.executeStructured<T>(...)`
    // (returns a Result<StructuredResponse<T>>). The reified <T> overload derives the
    // serializer for us. `fixingParser` is the structure-repair/retry safety net.
    val response = executor.executeStructured<CodeExplanation>(
        prompt,
        OpenAIModels.Chat.GPT4o,
        emptyList(),                                         // few-shot examples (none here)
        StructureFixingParser(OpenAIModels.Chat.GPT4o, 2),  // re-prompt up to 2x to fix JSON
    ).getOrThrow()

    val explanation = response.data
    println("Summary:  ${explanation.summary}")
    println("Language: ${explanation.language}")
    println("Gotchas:")
    explanation.gotchas.forEach { println("  - $it") }
}
