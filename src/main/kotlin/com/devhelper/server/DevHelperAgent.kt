package com.devhelper.server

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.features.opentelemetry.feature.OpenTelemetry
import ai.koog.agents.features.opentelemetry.feature.OpenTelemetryConfig
import com.devhelper.llm.Providers
import com.devhelper.tools.DevHelperTools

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

fun buildDevHelperAgent() = AIAgent(
    promptExecutor = Providers.executor,
    llmModel = Providers.defaultModel,
    systemPrompt = "You are Dev Helper, a concise assistant for software developers.",
    toolRegistry = ToolRegistry { tools(DevHelperTools()) },
) {
    install(OpenTelemetry.Feature) { devHelperTracing() }
}