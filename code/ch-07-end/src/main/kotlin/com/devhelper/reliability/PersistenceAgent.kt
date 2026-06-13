package com.devhelper.reliability

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.snapshot.feature.Persistence
import ai.koog.agents.snapshot.providers.InMemoryPersistenceStorageProvider
import com.devhelper.llm.Providers
import kotlinx.coroutines.runBlocking

/**
 * Section 6 — reliability via the Persistence feature (checkpointing).
 *
 * With Persistence installed and automatic persistence on, Koog snapshots the agent's state as
 * it runs. If a run is interrupted, you can resume from the last checkpoint instead of starting
 * over. Here we use the in-memory provider (state lives for the process); swap in
 * `JVMFilePersistenceStorageProvider(path)` to make checkpoints survive across runs.
 *
 * Run it with:  ./gradlew run -PmainClass=com.devhelper.reliability.PersistenceAgentKt
 */
fun main() = runBlocking {
    val agent = AIAgent(
        promptExecutor = Providers.executor,
        llmModel = Providers.defaultModel,
        systemPrompt = "You are Dev Helper, a concise assistant for software developers.",
    ) {
        // Features install in this trailing lambda (a FeatureContext receiver).
        install(Persistence.Feature) {
            storage = InMemoryPersistenceStorageProvider()   // in-memory checkpoint store
            enableAutomaticPersistence = true                // snapshot after each node
        }
    }

    val answer = agent.run("Give me one tip for writing reliable software.")
    println(answer)
    println("\n(Checkpointing was active — with a file provider this state would survive a restart.)")
}
