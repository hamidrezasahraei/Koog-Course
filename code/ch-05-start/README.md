# Dev Helper — Kotlin AI Agents with Koog

Example project for the Udemy course **"Kotlin AI Agents with Koog"**. We build a small
developer-assistant agent ("Dev Helper") step by step, one concept per lecture.

- **Language/Build:** Kotlin `2.3.10`, Gradle `8.14` (via wrapper), **JDK 17 toolchain**
  (Gradle auto-provisions JDK 17 if your machine only has a newer JDK).
- **Koog version:** core & features on stable `1.0.0` (released 2026-05-21); the modules that
  only exist in the beta stream — simple executors, `rag-vector`, MCP, the Ktor plugin — on
  `1.0.0-beta-preview7`. Both pinned in [`gradle/libs.versions.toml`](gradle/libs.versions.toml)
  (`koog` and `koogBeta`); set `koog` to `1.0.0-preview7` for a fully coherent beta line.
- **Primary LLM provider:** OpenAI `GPT-4o`, key read from the `OPENAI_API_KEY` env var.
- **Free local fallback:** Ollama running `llama3.2`.

## Prerequisites

```bash
# OpenAI (primary) — never hardcode this; export it in your shell:
export OPENAI_API_KEY="sk-..."

# Ollama (free local fallback) — install from https://ollama.com, then:
ollama pull llama3.2
ollama serve   # usually already running as a service
```

> The repo never stores secrets. Keys are read from the environment only. A `.env` file is
> git-ignored if you prefer to keep one locally and `source` it before running.

## Running

```bash
./gradlew build          # compile everything
./gradlew run            # run the section's default main
# Run a specific example main directly:
./gradlew run -PmainClass=com.devhelper.HelloAgentKt
```

### Runnable examples (grows each section)

Every example main lives in its own package so each file can have its own `main()`.

| Command (`./gradlew run -PmainClass=...`)        | Section | What it shows                         |
|--------------------------------------------------|---------|---------------------------------------|
| `com.devhelper.MainKt`                           | —       | Welcome / launcher (default)          |
| `com.devhelper.hello.HelloAgentKt`               | 2       | First agent on OpenAI GPT-4o          |
| `com.devhelper.local.LocalAgentKt`               | 2       | Same agent on free local Ollama       |
| `com.devhelper.structured.StructuredAgentKt`     | 3       | Typed structured output + fix/retry   |
| `com.devhelper.tools.agent.ToolAgentKt`          | 4       | Agent selecting among multiple tools  |
| `com.devhelper.tools.streaming.StreamingAgentKt` | 4       | Streaming tokens to stdout            |
| `com.devhelper.tools.parallel.ParallelToolsAgentKt` | 4    | Parallel tool calls                   |
| `com.devhelper.graph.StrategyAgentKt`            | 5       | Explicit graph + conditional retry    |
| `com.devhelper.reliability.PersistenceAgentKt`   | 6       | Persistence / checkpointing           |
| `com.devhelper.compression.CompressionAgentKt`   | 6       | History compression                   |
| `com.devhelper.rag.RagAgentKt`                   | 6       | RAG over docs/ (embeddings)           |
| `com.devhelper.memory.MemoryAgentKt`             | 6       | Cross-session memory (`--args=recall`)|
| `com.devhelper.mcp.McpAgentKt`                    | 7       | MCP tools merged in (needs Node/npx)  |
| `com.devhelper.switching.ProviderSwitchAgentKt`  | 7       | OpenAI↔Ollama mid-chat, same history   |
| `com.devhelper.server.ChatServerKt`              | 8       | Ktor `POST /chat` server + OTel        |
| `com.devhelper.eval.EvalScriptKt`                | 8       | 3-prompt pass/fail eval harness        |

### Section 8 — running the server

```bash
./gradlew run -PmainClass=com.devhelper.server.ChatServerKt   # starts on :8080
curl -s localhost:8080/chat -H 'Content-Type: application/json' -d '{"message":"What is 6*7?"}'
# -> {"answer":"42"}
```

Tracing: set `LANGFUSE_PUBLIC_KEY` / `LANGFUSE_SECRET_KEY` (and optionally `LANGFUSE_HOST`) to
export traces to Langfuse; if unset, the agent logs traces to the console instead. The input
guardrail blocks a small set of disallowed topics before the request reaches the LLM.

## How branches map to course sections

Each section is its own git branch, branched from the previous section's final commit.
`main` tracks the end of Section 8.

| Branch       | Section | Concept                                                        |
|--------------|---------|----------------------------------------------------------------|
| `section-01` | 1       | Project skeleton (no Koog yet)                                 |
| `section-02` | 2       | First agent (OpenAI) + free local Ollama fallback             |
| `section-03` | 3       | Structured output + config (temperature, system prompt)       |
| `section-04` | 4       | Tools: `ToolSet` / `ToolRegistry`, streaming, parallel calls  |
| `section-05` | 5       | Graph workflow (`strategy { ... }`) with conditional retry    |
| `section-06` | 6       | Persistence, history compression, RAG, cross-session memory   |
| `section-07` | 7       | MCP tools + runtime provider switching (OpenAI ↔ Ollama)      |
| `section-08` | 8       | Ktor server, OpenTelemetry/Langfuse, guardrails + eval        |

### Downloadable snapshots

For students who don't use git, every section is also exported as a plain, runnable copy under
[`code/`](code/): `code/ch-0N-start/` (state at the start of the section) and
`code/ch-0N-end/` (state at the end). `ch-0N-end` equals `ch-0(N+1)-start`.

See [`BRANCH-LOG.md`](BRANCH-LOG.md) for a per-section "what changed" narration and the full
list of checkpoint tags.
