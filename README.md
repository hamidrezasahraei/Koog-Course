# Koog Course Project – Kotlin AI Agents Framework

A comprehensive 8-section Udemy course building AI agents with **Koog 1.0.0** on the JVM.

## Course Overview

This project demonstrates how to build production-grade LLM-powered agents in Kotlin using the **Koog framework**. Each section introduces new concepts, APIs, and patterns, from hello-world agents to a full HTTP server with observability.

### Sections

1. **Section 1: Hello World** — Simple agent setup with Koog core
2. **Section 2: Multiple Providers** — OpenAI + Ollama (local LLM)
3. **Section 3: Structured Output** — Type-safe JSON parsing from LLMs
4. **Section 4: Tools & Multi-Provider Executor** — LLM tool-calling patterns
5. **Section 5: Graph Strategies** — Explicit agent control flow with retry edges
6. **Section 6: Reliability & Memory** — Persistence, history compression, RAG, fact storage
7. **Section 7: MCP & Provider Switching** — Model Context Protocol servers, runtime provider switching
8. **Section 8: Production Server** — Ktor HTTP endpoint with OpenTelemetry tracing

## Tech Stack

- **Kotlin** 2.3.10
- **Gradle** 8.14, JDK 17
- **Koog Framework:**
  - `1.0.0` stable (core, features, agents)
  - `1.0.0-beta-preview7` (beta: executors, RAG, MCP, Ktor)
- **LLM Providers:** OpenAI, Ollama (local)
- **Observability:** OpenTelemetry + Langfuse
- **Web Server:** Ktor 3.3.3 + Netty

## Getting Started

### Prerequisites

```bash
java -version  # JDK 17+
./gradlew --version
export OPENAI_API_KEY="sk-..."
```

### Run Examples

```bash
# Section 1: Hello World
./gradlew run -PmainClass=com.devhelper.hello.HelloAgentKt

# Section 4: Tool Calling
./gradlew run -PmainClass=com.devhelper.tools.agent.ToolAgentKt

# Section 6: RAG
./gradlew run -PmainClass=com.devhelper.rag.RagAgentKt

# Section 8: HTTP Server
./gradlew run -PmainClass=com.devhelper.server.ChatServerKt

# Test server
curl -s localhost:8080/chat \
  -H 'Content-Type: application/json' \
  -d '{"message":"What is 6*7?"}'
```

## Key Patterns

### Multi-Provider Executor
```kotlin
val executor = MultiLLMPromptExecutor(
  RetryingLLMClient(OpenAILLMClient(openAiKey)),
  OllamaClient()
)
val response = executor.execute(prompt, OpenAIModels.Chat.GPT4o)
```

### Tool Calling
```kotlin
class DevHelperTools : ToolSet {
  @Tool
  fun calculator(a: Int, b: Int) = a + b
}
```

### Graph Strategies
```kotlin
strategy<String, String> {
  edge(request forwardTo tools)
  edge(tools forwardTo results)
  edge(results forwardTo request onToolCalls { true })
  edge(results forwardTo nodeFinish onTextMessage { true })
}
```

### RAG
```kotlin
val storage = InMemoryTextDocumentEmbeddingStorage(embedder, JVMDocumentProvider)
storage.add(docs)
val results = storage.search(SimilaritySearchRequest("query", limit = 2))
```

### Ktor Server
```kotlin
install(Koog) {
  llm { openAI(key); ollama() }
  agentConfig { ... }
}
routing {
  post("/chat") {
    val answer = aiAgent(request.message, model)
    call.respond(ChatResponse(answer))
  }
}
```

## Environment Variables

- `OPENAI_API_KEY` – OpenAI API key (required for most sections)
- `OLLAMA_BASE_URL` – Ollama server (default: http://localhost:11434)
- `LANGFUSE_PUBLIC_KEY` – Observability (optional)
- `LANGFUSE_SECRET_KEY` – Observability (optional)

## Verification Reports

All APIs verified end-to-end:
- **SECTION6-VERIFY-REPORT.md** – Persistence, Compression, RAG, Memory
- **SECTION7-VERIFY-REPORT.md** – MCP integration, provider switching
- **SECTION8-VERIFY-REPORT.md** – Ktor server, OpenTelemetry tracing

## Project Structure

```
src/main/kotlin/com/devhelper/
├── hello/          §1 – Hello world
├── local/          §2 – Ollama
├── structured/     §3 – Structured output
├── tools/          §4 – Tool calling
├── graph/          §5 – Graph strategies
├── reliability/    §6 – Persistence
├── rag/            §6 – RAG
├── memory/         §6 – Facts
├── mcp/            §7 – MCP
├── switching/      §7 – Provider switching
├── server/         §8 – Ktor server
└── llm/            Shared – Providers & executors
```

## Git History

Linear history with section tags:
```
ch-01-end, ch-02-end, ..., ch-08-end
```

## License

See LICENSE file.

## Contact

For course inquiries: hamidrezashr@gmail.com

---

Built with **Koog** — The JVM framework for LLM agents.
