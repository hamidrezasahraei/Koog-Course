package com.devhelper.memory

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Section 6 — cross-session memory exposed as tools.
 *
 * API note (say on camera): Koog 1.0.0's stable surface ships the *ChatMemory* feature
 * (in-session chat history). The richer fact-based memory (Concept/Fact `AgentMemory`) lives in
 * the beta stream, so to demonstrate durable, cross-session recall on the stable surface we back
 * a couple of tools with a small JSON file. Run the agent once to store a fact, run it again to
 * see it recalled — the file survives between processes.
 */
class MemoryTools(private val file: File = File(".devhelper-memory.json")) : ToolSet {

    private val json = Json { prettyPrint = true }

    private fun load(): MutableList<String> =
        if (file.exists()) json.decodeFromString<List<String>>(file.readText()).toMutableList()
        else mutableListOf()

    @Tool
    @LLMDescription("Store a durable fact about the user so it can be recalled in future sessions.")
    fun rememberFact(
        @LLMDescription("The fact to remember, e.g. 'prefers Kotlin over Java'.") fact: String,
    ): String {
        val facts = load()
        facts += fact
        file.writeText(json.encodeToString<List<String>>(facts))
        return "Remembered: $fact"
    }

    @Tool
    @LLMDescription("Recall everything previously remembered about the user.")
    fun recallFacts(): String {
        val facts = load()
        return if (facts.isEmpty()) "I don't remember anything yet."
        else facts.joinToString("\n") { "- $it" }
    }
}
