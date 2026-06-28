package com.devhelper.server

import ai.koog.agents.features.opentelemetry.feature.OpenTelemetry
import ai.koog.ktor.Koog
import ai.koog.ktor.aiAgent
import com.devhelper.llm.Providers
import com.devhelper.tools.DevHelperTools
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable

@Serializable
data class ChatRequest(val message: String)

@Serializable
data class ChatResponse(val answer: String)

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port) {
        install(ContentNegotiation) { json() }

        install(Koog) {
            llm {
                System.getenv("OPENAI_API_KEY")?.takeIf { it.isNotBlank() }?.let { openAI(it) }
                ollama()   // free local provider (http://localhost:11434)
            }
            agentConfig {
                prompt("dev-helper") {
                    system("You are Dev Helper, a concise assistant for software developers.")
                }
                registerTools { tools(DevHelperTools()) }
                install(OpenTelemetry.Feature) { devHelperTracing() }
            }
        }

        routing {
            post("/chat") {
                val request = call.receive<ChatRequest>()

                guardrailViolation(request.message)?.let { refusal ->
                    call.respond(ChatResponse(refusal))
                    return@post
                }

                val answer = aiAgent(request.message, Providers.defaultModel)
                call.respond(ChatResponse(answer))
            }
        }
    }.start(wait = true)
}