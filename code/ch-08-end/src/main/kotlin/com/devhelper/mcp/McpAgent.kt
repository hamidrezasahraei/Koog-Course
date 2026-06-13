package com.devhelper.mcp

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.mcp.McpToolRegistryProvider
import ai.koog.agents.mcp.fromProcess          // JVM extension: build a registry from a stdio process
import com.devhelper.llm.Providers
import com.devhelper.tools.DevHelperTools
import kotlinx.coroutines.runBlocking

/**
 * Section 7 — connect to an MCP (Model Context Protocol) server and merge its tools.
 *
 * API note (say on camera): MCP integration ships only in Koog's BETA stream in 1.0.0
 * (`ai.koog:agents-mcp`, latest `1.0.0-beta-preview7`; no stable 1.0.0 build yet). It's pinned
 * via the `koogBeta` version in the catalog; the core/features stay on stable 1.0.0.
 *
 * We launch a public stdio MCP server with `npx`, turn its tools into a Koog `ToolRegistry`
 * via `McpToolRegistryProvider.fromProcess(...)`, and MERGE it with our own DevHelperTools
 * using `ToolRegistry.plus`. The agent can now use both local and MCP tools.
 *
 * Prereq: Node.js installed (so `npx` works). Run with:
 *   ./gradlew run -PmainClass=com.devhelper.mcp.McpAgentKt
 */
fun main() = runBlocking {
    // A simple public stdio server that exposes demo tools (echo, add, etc.).
    val process = ProcessBuilder(
        "npx", "-y", "@modelcontextprotocol/server-everything",
    ).start()

    try {
        // Discover the server's tools as a Koog ToolRegistry...
        val mcpTools: ToolRegistry = McpToolRegistryProvider.fromProcess(process)

        // ...and merge with our own tools so the agent sees both sets.
        val registry = mcpTools + ToolRegistry { tools(DevHelperTools()) }

        val agent = AIAgent(
            promptExecutor = Providers.executor,
            llmModel = Providers.defaultModel,
            systemPrompt = "You are Dev Helper. You may use local tools and tools provided by the MCP server.",
            toolRegistry = registry,
        )

        println("Available tools: " + registry.tools.joinToString { it.name })
        println(agent.run("Use an available tool to add 2 and 40, then tell me the result."))
    } finally {
        process.destroy()
    }
}
