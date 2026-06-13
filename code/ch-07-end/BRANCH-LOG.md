# Branch & Checkpoint Log

Read-aloud narration for the course. Koog: **1.0.0** core/features + **1.0.0-beta-preview7** for
the beta-stream modules (simple executors, rag-vector, MCP, Ktor plugin). Kotlin **2.3.10**,
Gradle **8.14**, JDK **17** toolchain.

Each section is a branch off the previous section's final commit. `main` == end of Section 8.

---

## section-01 — Project skeleton
Branched from: initial commit.

We start with a clean Kotlin/JVM Gradle project: a version catalog
(`gradle/libs.versions.toml`), JDK 17 toolchain, the Gradle wrapper, and a `Main.kt` that just
prints a welcome line. No Koog yet — the goal is a green `./gradlew build` so the toolchain is
proven before we add AI.

Checkpoint tags:
- `ch-1.1-skeleton` — Gradle project, version catalog, toolchain, welcome `main`.

Snapshots: `code/ch-01-start`, `code/ch-01-end` (== `code/ch-02-start`).

---

## section-02 — First agent + free local fallback
Branched from: `section-01` final commit.

We add Koog (`ai.koog:koog-agents:1.0.0`) and write our first agent. `HelloAgent` talks to
OpenAI GPT-4o; `LocalAgent` is the *same* agent pointed at a free local Ollama `llama3.2`.
The teaching beat: an agent is just executor + system prompt + model, and swapping providers
is a one- or two-line change.

API note (say on camera): we use the `simpleOpenAIExecutor(apiKey)` / `simpleOllamaAIExecutor()`
helpers from `ai.koog:prompt-executor-llms-all`. In 1.0.0 that module ships in Koog's *beta*
stream (latest `1.0.0-beta-preview7`), so it's pinned via the `koogBeta` version in the catalog
while core/features stay on stable `1.0.0`. The AIAgent constructor parameter is `promptExecutor`.

Checkpoint tags:
- `ch-2.2-deps` — add the Koog dependency to the version catalog + build.
- `ch-2.3-openai-agent` — `HelloAgent` (OpenAI GPT-4o).
- `ch-2.4-ollama-agent` — `LocalAgent` (free local Ollama llama3.2).

Snapshots: `code/ch-02-start` (== `ch-01-end`), `code/ch-02-end`.

---

## section-03 — Structured output + config
Branched from: `section-02` final commit.

Instead of free-text, the agent fills in a Kotlin data class (`CodeExplanation`). We add the
kotlinx-serialization plugin, mark the class `@Serializable`, and call
`executor.executeStructured<CodeExplanation>(...)`. Koog turns the type into a JSON schema,
asks the model for JSON, and parses it back. The `StructureFixingParser` is the safety net: if
the JSON is malformed it re-prompts the model to repair it. We also show config — `systemPrompt`
and `temperature` set via `LLMParams` on the prompt.

API note (say on camera): structured output lives on the executor as
`executeStructured<T>(...)` returning `Result<StructuredResponse<T>>`; read the value from
`.data`. (Some older docs show an agent-level helper; the executor extension is the stable path.)

Checkpoint tags:
- `ch-3.2-structured-output` — `@Serializable CodeExplanation` + `executeStructured` + fixer.
- `ch-3.3-config` — system prompt + temperature via `LLMParams`.

Snapshots: `code/ch-03-start` (== `ch-02-end`), `code/ch-03-end`.

---

## section-04 — Tools (the heart)
Branched from: `section-03` final commit.

The big one. `DevHelperTools` is a `ToolSet` with three `@Tool` functions —
`calculator`, `wordCount`, `lookupDocs` — each described for the model with `@LLMDescription`.
We register the whole set into a `ToolRegistry` and give it to the agent, which then *chooses*
the right tool(s). We also add a streaming example (tokens to stdout via `executeStreaming` +
`filterTextOnly`) and a parallel-tool-calls example (the tools print their thread so you can
see independent calls run concurrently).

This section also introduces `Providers` — the **multi-provider executor** (OpenAI + Ollama in
one `MultiLLMPromptExecutor`). From here, swapping the model/provider is a one-line change in
`Providers.kt`, which we lean on in Sections 5–7.

API note (say on camera): register a whole set with `ToolRegistry { tools(DevHelperTools()) }`
(`ToolSet` auto-exposes its `@Tool` methods). Streaming returns a Kotlin `Flow<StreamFrame>`;
the docs' reactive `Flow.Publisher` overload is the Java-interop one.

Checkpoint tags:
- `ch-4.2-first-tool` — `Providers` multi-provider executor + first tool wired up.
- `ch-4.3-multi-tool` — full `DevHelperTools` set + `ToolAgent` choosing among tools.
- `ch-4.4-parallel-streaming` — streaming + parallel-tool-calls demos.

Snapshots: `code/ch-04-start` (== `ch-03-end`), `code/ch-04-end`.

---

## section-05 — Graph workflow
Branched from: `section-04` final commit.

We refactor the agent to an explicit graph: `strategy("dev-helper") { ... }` with
`nodeLLMRequest`, `nodeExecuteTools`, and `nodeLLMSendToolResults`, wired by typed edges
(`forwardTo` + `onToolCalls` / `onTextMessage`). The payoff is the **conditional retry edge**:
tool results ALWAYS go back to the model via `nodeLLMSendToolResults`; the retry branches off
`sendResults` — when the model emits our `NO_ANSWER` token (read via `assistant.textContent()`),
we loop back to `request` with a nudge. `maxIterations` caps the loop. `lookupDocs` returns `""`
for unknown topics and an `"ERROR: …"` string on a simulated outage. The file ends with a
comment contrasting graph vs. functional strategies.

API note (say on camera): edges connect nodes with the infix `forwardTo` (member of the node),
then refine with `onToolCalls { }` / `onTextMessage { }` / `onCondition { }` / `transformed { }`.
There's no `onAssistantMessage`; route final text with `onTextMessage`. Parallel tool execution
is opt-in via `nodeExecuteTools(parallel = true)`; the OpenAI client is wrapped in
`RetryingLLMClient` (auto-retry transient failures).

Checkpoint tags:
- `ch-5.2-graph` — explicit `strategy { }` graph (request / execute-tools / send-results).
- `ch-5.3-conditional-retry` — retry branches off `nodeLLMSendToolResults` on a `NO_ANSWER` token.

Snapshots: `code/ch-05-start` (== `ch-04-end`), `code/ch-05-end`.

---

## section-06 — Reliability + RAG + memory
Branched from: `section-05` final commit.

Four reliability/knowledge features:
- **Persistence** (`PersistenceAgent`): install the `Persistence` feature with the in-memory
  provider and automatic checkpointing; swap in a file provider for cross-run restore.
- **History compression** (`CompressionAgent`): `nodeLLMCompressHistory` with the `WholeHistory`
  strategy to keep long sessions inside the context window.
- **RAG** (`RagAgent`): embed the `docs/` markdown into Koog's vector storage (the `rag-vector`
  beta module: `InMemoryTextDocumentEmbeddingStorage` + `LLMEmbedder`, similarity search) and
  expose retrieval as a `searchDocs` tool the agent calls before answering.
- **Memory** (`MemoryAgent`): durable, cross-session facts via file-backed `rememberFact` /
  `recallFacts` tools — store on run 1, recall on run 2.

API notes (say on camera):
- Features install in the `AIAgent(...) { install(Persistence.Feature) { ... } }` trailing lambda.
- RAG uses the `rag-vector` beta module (`koogBeta` in the catalog); swap
  `InMemoryTextDocumentEmbeddingStorage` for `JVMFileDocumentEmbeddingStorage` to persist on disk.
- For memory we keep a small, dependency-light file-backed fact store (concise + survives
  restarts). Koog also offers a heavier `LongTermMemory` beta feature for embedding-based memory.

Checkpoint tags:
- `ch-6.2-persistence` — Persistence feature + in-memory checkpointing.
- `ch-6.3-compression` — `nodeLLMCompressHistory`.
- `ch-6.4-rag` — `docs/` corpus + `InMemoryRag` + `searchDocs` tool.
- `ch-6.5-memory` — cross-session fact memory tools.

Snapshots: `code/ch-06-start` (== `ch-05-end`), `code/ch-06-end`.

---

## section-07 — MCP + provider switching
Branched from: `section-06` final commit.

- **MCP** (`McpAgent`): launch a public stdio MCP server with `npx`, turn its tools into a
  `ToolRegistry` via `McpToolRegistryProvider.fromProcess(...)`, and merge it with our local
  `DevHelperTools` using `ToolRegistry.plus`. The agent then uses both tool sets.
- **Provider switching** (`ProviderSwitchAgent`): one `MultiLLMPromptExecutor` holds both
  providers; we run turn 1 on GPT-4o and turn 2 on llama3.2 over the *same* `Prompt`, so history
  is preserved across the switch.
- **A2A / ACP** (`Interop.kt`): commented pointers showing where agent-to-agent protocols plug in.

API note (say on camera): MCP integration ships only in the **beta** stream in 1.0.0
(`ai.koog:agents-mcp:1.0.0-beta-preview7`; no stable build), pinned separately in the catalog.
Its transitive `*-preview7` core modules resolve up to stable `1.0.0`, so only `agents-mcp`
itself is beta. The stdio helper is the extension `McpToolRegistryProvider.fromProcess(process)`.

Checkpoint tags:
- `ch-7.2-mcp` — connect to an MCP server and merge its tools.
- `ch-7.3-provider-switch` — switch OpenAI↔Ollama at runtime without losing history; A2A/ACP stubs.

Snapshots: `code/ch-07-start` (== `ch-06-end`), `code/ch-07-end`.

---

## section-08 — Ktor deployment + observability
Branched from: `section-07` final commit. Merged into `main` at the end.

- **Ktor server** (`ChatServer`): the Koog **Ktor plugin** (`install(Koog) { llm { ... }; agentConfig
  { ... } }`) wires providers + a default agent; the route runs it with `aiAgent(message, model)`.
  `POST /chat {"message":"..."}` returns `{"answer":"..."}` as JSON.
- **Observability** (`DevHelperAgent.devHelperTracing`): install the OpenTelemetry feature; export
  to Langfuse if `LANGFUSE_*` env vars are set, else fall back to verbose console tracing. The same
  config is reused by the eval agent and the Ktor plugin's `agentConfig`.
- **Guardrail** (`Guardrail`): a minimal input content check that blocks disallowed topics before
  the LLM is called.
- **Eval** (`EvalScript`): runs 3 fixed prompts and prints PASS/FAIL against expected substrings.

API notes (say on camera):
- The Koog **Ktor plugin** (`ai.koog:koog-ktor`) is beta-only in 1.0.0 (`koogBeta` in the catalog);
  configure it with `install(Koog) { llm { openAI(key); ollama() }; agentConfig { ... } }` and run
  agents from routes with `aiAgent(...)`.
- OpenTelemetry is stable in the umbrella; Langfuse export is `addLangfuseExporter()` (reads
  `LANGFUSE_*` from env) and `setVerbose(true)` is the console fallback. Koog wraps OTel via its
  own `io.opentelemetry.kotlin` types.

Checkpoint tags:
- `ch-8.1-ktor` — Ktor `POST /chat` server.
- `ch-8.2-otel` — OpenTelemetry + Langfuse/console exporter.
- `ch-8.3-guardrails-eval` — input guardrail + eval harness.

Snapshots: `code/ch-08-start` (== `ch-07-end`), `code/ch-08-end`.

`main` is fast-forwarded to this branch — it equals the end of Section 8.
