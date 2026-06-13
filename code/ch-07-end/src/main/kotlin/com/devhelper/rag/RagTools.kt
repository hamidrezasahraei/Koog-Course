package com.devhelper.rag

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet

/**
 * Section 6 — expose retrieval to the agent as a tool.
 *
 * The agent doesn't know about embeddings; it just sees a `searchDocs` tool. When it needs
 * project knowledge, it calls this tool, and we return the most relevant doc chunks for the
 * model to ground its answer on. Tool methods may be `suspend` — Koog handles that.
 */
class RagTools(private val rag: InMemoryRag) : ToolSet {

    @Tool
    @LLMDescription("Search the project's documentation and return the most relevant snippets for a query.")
    suspend fun searchDocs(
        @LLMDescription("What to look up in the docs, e.g. 'how do coroutines work'.") query: String,
    ): String {
        val hits = rag.search(query, topK = 2)
        return if (hits.isEmpty()) "No relevant docs found." else hits.joinToString("\n---\n")
    }
}
