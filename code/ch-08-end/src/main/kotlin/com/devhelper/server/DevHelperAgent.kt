package com.devhelper.server

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.features.opentelemetry.feature.OpenTelemetry
import ai.koog.agents.features.opentelemetry.feature.OpenTelemetryConfig
import ai.koog.agents.features.opentelemetry.integration.langfuse.addLangfuseExporter
import com.devhelper.llm.Providers
import com.devhelper.tools.DevHelperTools

/**
 * Section 8 — shared OpenTelemetry configuration.
 *
 * Export traces to Langfuse if its credentials are present in the environment; otherwise fall
 * back to verbose console tracing so the project still runs without a Langfuse account. This is
 * reused by both the standalone agent (eval) and the Ktor server's Koog plugin.
 */
fun OpenTelemetryConfig.devHelperTracing() {
    setServiceInfo("dev-helper", "1.0.0", "course")

    val langfusePublic = System.getenv("LANGFUSE_PUBLIC_KEY")
    val langfuseSecret = System.getenv("LANGFUSE_SECRET_KEY")
    if (!langfusePublic.isNullOrBlank() && !langfuseSecret.isNullOrBlank()) {
        addLangfuseExporter()   // reads LANGFUSE_HOST / LANGFUSE_PUBLIC_KEY / LANGFUSE_SECRET_KEY
    } else {
        setVerbose(true)        // console fallback
    }
}

/**
 * A standalone, OpenTelemetry-instrumented agent. Used by the eval harness; the Ktor server
 * builds its agent through the Koog plugin instead (see ChatServer.kt).
 */
fun buildDevHelperAgent() = AIAgent(
    promptExecutor = Providers.executor,
    llmModel = Providers.defaultModel,
    systemPrompt = "You are Dev Helper, a concise assistant for software developers.",
    toolRegistry = ToolRegistry { tools(DevHelperTools()) },
) {
    install(OpenTelemetry.Feature) { devHelperTracing() }
}
