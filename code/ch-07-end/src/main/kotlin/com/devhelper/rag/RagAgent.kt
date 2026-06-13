package com.devhelper.rag

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.embeddings.local.LLMEmbedder
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import com.devhelper.llm.Providers
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * Section 6 — Retrieval-Augmented Generation end to end.
 *
 * 1) embed the docs/ folder into an in-memory store,
 * 2) give the agent a `searchDocs` tool backed by that store,
 * 3) ask a question whose answer lives in the docs — the agent retrieves, then answers.
 *
 * Uses OpenAI embeddings (text-embedding-3-small), so it needs OPENAI_API_KEY.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.rag.RagAgentKt
 */
fun main() = runBlocking {
    val apiKey = System.getenv("OPENAI_API_KEY")
        ?: error("Set OPENAI_API_KEY (RAG uses OpenAI embeddings).")

    // The embedder turns text into vectors. LLMEmbedder wraps an LLM client + an embedding model.
    val embedder = LLMEmbedder(OpenAILLMClient(apiKey), OpenAIModels.Embeddings.TextEmbedding3Small)

    val rag = InMemoryRag(embedder)
    rag.indexMarkdownFolder(File("docs"))   // embed our 4 markdown files

    val agent = AIAgent(
        promptExecutor = Providers.executor,
        llmModel = Providers.defaultModel,
        systemPrompt = "You are Dev Helper. When asked about the project, call searchDocs and " +
            "ground your answer in the returned snippets.",
        toolRegistry = ToolRegistry { tools(RagTools(rag)) },
    )

    val answer = agent.run("According to our docs, what is the difference between launch and async in Kotlin coroutines?")
    println("\nAgent: $answer")
}
