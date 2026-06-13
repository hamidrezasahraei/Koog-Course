# Dev Helper — Project Report (handoff for course-content generation)

> **Purpose of this document.** This is a single source-of-truth description of the example
> project for the Udemy course **"Kotlin AI Agents with Koog."** Hand it to a content/slides
> session together with the repository. Everything here was verified against the actual code and
> **confirmed at runtime** (see §9). When generating slides/transcripts, prefer the facts in this
> report over any prior assumptions — Koog's docs are sometimes ahead of/behind the published
> artifacts, and several APIs differ from the original implementation prompt (see §4).

---

## 1. Course at a glance

- **Title:** Kotlin AI Agents with Koog
- **Artifact built across the course:** "Dev Helper," a developer-assistant agent, grown one
  concept per lecture from an empty Gradle project to a deployed, observable HTTP service.
- **Audience:** Kotlin/JVM developers new to LLM agents. Assumes Kotlin basics + coroutines
  familiarity; teaches all Koog/agent concepts from scratch.
- **Pedagogy:** each step adds ONE concept in ~30–80 lines; clarity over cleverness; one runnable
  `main` per concept, each in its own package.
- **Two providers throughout:** OpenAI **GPT‑4o** (primary, key from env) and a **free local
  Ollama llama3.2** fallback — switching is a one-line change.

## 2. Authoritative environment & versions (use these exact values on slides)

| Thing | Value |
|---|---|
| Language | Kotlin **2.3.10** |
| Build | Gradle **8.14** (wrapper), `application` + version catalog |
| JDK | **17 toolchain** (auto-provisioned via foojay if only a newer JDK is installed) |
| Koog core/features | **1.0.0** (stable; released 2026‑05‑21) — catalog var `koog` |
| Koog beta-stream modules | **1.0.0-beta-preview7** — catalog var `koogBeta` |
| Ktor (server) | **3.3.3** (matches what Koog pulls) |
| kotlinx-coroutines | 1.10.2 · kotlinx-serialization plugin 2.3.10 · logback 1.5.18 |

**Why two Koog versions (important talking point):** Koog 1.0.0 split into a *stable* surface and
a *beta* stream. Several capabilities the course needs ship **only** in the beta stream (their
newest published version is `1.0.0-beta-preview7`, built against core `1.0.0-preview7`, which
resolves up to stable `1.0.0`). So the project pins stable `1.0.0` for core/features and
`1.0.0-beta-preview7` for: **simple executors, rag-vector, MCP, the Ktor plugin**. Setting `koog`
to `1.0.0-preview7` would give a single fully-coherent beta line; the mixed pinning keeps core on
the newest stable. Both compile and run (verified).

Build/run:
```bash
./gradlew build                                   # compile everything
./gradlew run -PmainClass=<package.ClassKt>       # run any example (table in §6)
export OPENAI_API_KEY=sk-...                       # OpenAI path
ollama serve & ollama pull llama3.2                # local path (official build; see SETUP.md)
tools/smoke-test.sh                                # runs key examples, auto-skips missing prereqs
```

## 3. Repository layout

```
build.gradle.kts, settings.gradle.kts, gradle/libs.versions.toml   # build + pinned versions
README.md            # student-facing overview, run table, branch map
BRANCH-LOG.md        # per-section "what changed" narration + checkpoint tags (read-aloud)
SETUP.md             # runtime setup (Ollama/OpenAI/Langfuse) + smoke test
PROJECT-REPORT.md    # THIS file
docs/                # RAG corpus: koog.md, coroutines.md, gradle.md, agents.md
tools/snapshot.sh    # exports code/ snapshots ; tools/smoke-test.sh  # runtime checks
code/ch-0N-start|end # 16 downloadable full-project snapshots (one pair per section)
src/main/resources/  # application.yaml (server config notes), logback.xml
src/main/kotlin/com/devhelper/
  Main.kt                         # launcher / welcome (default mainClass)
  hello/HelloAgent.kt             # §2 OpenAI agent
  local/LocalAgent.kt             # §2 Ollama agent
  structured/StructuredAgent.kt   # §3 typed structured output
  tools/DevHelperTools.kt         # §4 ToolSet (calculator, wordCount, lookupDocs)
  llm/Providers.kt                # §4 multi-provider executor + defaultModel (the 1-line switch)
  tools/agent/ToolAgent.kt        # §4 tool selection
  tools/streaming/StreamingAgent.kt   # §4 token streaming
  tools/parallel/ParallelToolsAgent.kt# §4 parallel tool calls
  graph/StrategyAgent.kt          # §5 explicit graph + conditional retry
  reliability/PersistenceAgent.kt # §6 persistence/checkpointing
  compression/CompressionAgent.kt # §6 history compression
  rag/InMemoryRag.kt, RagTools.kt, RagAgent.kt   # §6 RAG (rag-vector)
  memory/MemoryTools.kt, MemoryAgent.kt          # §6 cross-session memory
  mcp/McpAgent.kt                 # §7 MCP tools
  switching/ProviderSwitchAgent.kt# §7 runtime provider switch
  interop/Interop.kt              # §7 A2A/ACP pointers (comments only)
  server/DevHelperAgent.kt, ChatServer.kt, Guardrail.kt   # §8 Ktor + OTel + guardrail
  eval/EvalScript.kt              # §8 eval harness
```

## 4. ⚠️ API notes & deviations from the original prompt (critical for slide accuracy)

These differ from a naive reading of the Koog docs / the original spec. Slides and transcripts
**must** reflect the actual APIs below, not the older ones.

1. **`AIAgent` constructor param is `promptExecutor`** (not `executor`, which some docs show).
2. **Simple executors are beta.** `simpleOpenAIExecutor(apiKey)` / `simpleOllamaAIExecutor()` live
   in `ai.koog:prompt-executor-llms-all` (beta). They return a `MultiLLMPromptExecutor`.
3. **Structured output is on the executor:** `executor.executeStructured<T>(prompt, model,
   examples, StructureFixingParser(model, retries))` → `Result<StructuredResponse<T>>`; read
   `.getOrThrow().data`. (Not an agent-level call.)
4. **Graph edge DSL:** connect nodes with the infix `forwardTo`, then refine with
   `onToolCalls { }` / `onTextMessage { }` / `onCondition { }` / `transformed { }`. **There is no
   `onAssistantMessage`** — route the final text with `onTextMessage`. Nodes used:
   `nodeLLMRequest`, `nodeExecuteTools` (returns `ReceivedToolResults`), `nodeLLMSendToolResults`.
5. **No bundled vector store on the stable surface.** RAG uses the **beta `rag-vector`** module:
   `InMemoryTextDocumentEmbeddingStorage<Path,Path>(embedder, JVMDocumentProvider)` +
   `SimilaritySearchRequest(queryText=, limit=)`; documents are file `Path`s.
6. **Memory deviation.** Stable 1.0.0 ships **ChatMemory** (in-session). The fact-based memory
   (`LongTermMemory`, beta) is a heavy ingestion/retrieval/augmentation pipeline **and only has
   in-memory storage** (can't survive a restart out of the box). So for a concise, teachable,
   genuinely cross-session demo we use **file-backed `rememberFact`/`recallFacts` tools** (JSON in
   `.devhelper-memory.json`). Mention `LongTermMemory` exists for advanced use. *(This is the one
   place we intentionally did NOT use the named beta "AgentMemory" feature — explain why on slide.)*
7. **MCP is beta-only:** `ai.koog:agents-mcp`. Entry point `McpToolRegistryProvider.fromProcess(
   process)` (JVM extension) → a `ToolRegistry`; merge with `ToolRegistry.plus`.
8. **Koog Ktor plugin is beta-only:** `ai.koog:koog-ktor`. `install(Koog) { llm { openAI(key);
   ollama() }; agentConfig { prompt(...){ system(...) }; registerTools { ... }; install(
   OpenTelemetry.Feature){ ... } } }`; in a route call `aiAgent(message, model): String`.
9. **OpenTelemetry** is stable and in the umbrella, but Koog wraps OTel with its own
   `io.opentelemetry.kotlin` types. Langfuse export = `addLangfuseExporter()` (reads `LANGFUSE_*`
   from env); `setVerbose(true)` is the console fallback; `setServiceInfo(...)` sets the service.

Every one of these is annotated inline in the code with an `// API note:` comment.

## 5. Git workflow (branches, tags, snapshots)

- **Branches (one per section), each branched from the previous section's final commit; `main` ==
  end of Section 8:** `section-01 … section-08`, `main`.
- **20 checkpoint tags** (lecture-by-lecture; `git checkout <tag>` to show that exact state):
  `ch-1.1-skeleton`, `ch-2.2-deps`, `ch-2.3-openai-agent`, `ch-2.4-ollama-agent`,
  `ch-3.2-structured-output`, `ch-3.3-config`, `ch-4.2-first-tool`, `ch-4.3-multi-tool`,
  `ch-4.4-parallel-streaming`, `ch-5.2-graph`, `ch-5.3-conditional-retry`, `ch-6.2-persistence`,
  `ch-6.3-compression`, `ch-6.4-rag`, `ch-6.5-memory`, `ch-7.2-mcp`, `ch-7.3-provider-switch`,
  `ch-8.1-ktor`, `ch-8.2-otel`, `ch-8.3-guardrails-eval`.
- **16 snapshots** under `code/`: `ch-0N-start` and `ch-0N-end` for N=01..08; `ch-0N-end` ==
  `ch-0(N+1)-start`. `ch-01-start` is an intentional empty stub. Each is a full runnable copy.
- The history was authored cleanly (no "fixup" commits): each section commit reflects its final
  (beta-based) code. Dependencies are introduced incrementally per section (so `ch-2.2` adds only
  Koog + simple executors; `rag-vector` first appears at §6; `koog-ktor`/Ktor at §8; etc.).

## 6. Runnable examples (the run table)

`./gradlew run -PmainClass=<below>` — needs `OPENAI_API_KEY` and/or Ollama per the last column.

| mainClass | Section | Concept | Needs |
|---|---|---|---|
| `com.devhelper.MainKt` | — | launcher/welcome | nothing |
| `com.devhelper.hello.HelloAgentKt` | 2 | first OpenAI agent | OpenAI |
| `com.devhelper.local.LocalAgentKt` | 2 | same agent on Ollama | Ollama |
| `com.devhelper.structured.StructuredAgentKt` | 3 | typed output + fixer | OpenAI |
| `com.devhelper.tools.agent.ToolAgentKt` | 4 | tool selection | OpenAI* |
| `com.devhelper.tools.streaming.StreamingAgentKt` | 4 | token streaming | OpenAI* |
| `com.devhelper.tools.parallel.ParallelToolsAgentKt` | 4 | parallel tool calls | OpenAI* |
| `com.devhelper.graph.StrategyAgentKt` | 5 | explicit graph + retry | OpenAI* |
| `com.devhelper.reliability.PersistenceAgentKt` | 6 | checkpointing | OpenAI* |
| `com.devhelper.compression.CompressionAgentKt` | 6 | history compression | OpenAI* |
| `com.devhelper.rag.RagAgentKt` | 6 | RAG over docs/ | OpenAI (embeddings) |
| `com.devhelper.memory.MemoryAgentKt` | 6 | cross-session memory (`--args="recall"` on 2nd run) | OpenAI* |
| `com.devhelper.mcp.McpAgentKt` | 7 | MCP tools merged | OpenAI* + Node/npx |
| `com.devhelper.switching.ProviderSwitchAgentKt` | 7 | OpenAI↔Ollama, history kept | OpenAI + Ollama |
| `com.devhelper.server.ChatServerKt` | 8 | Ktor `POST /chat` server | OpenAI* or Ollama |
| `com.devhelper.eval.EvalScriptKt` | 8 | 3-prompt eval | OpenAI* |

\* = uses `Providers.defaultModel` (committed default GPT‑4o); flip the one line in
`Providers.kt` to run on Ollama instead.

## 7. Per-section deep dive (concept, files, API, talking points, checkpoints)

### Section 1 — Project skeleton (branch `section-01`)
- **Goal:** a green `./gradlew build` before any AI. Version catalog, JDK‑17 toolchain, wrapper,
  `Main.kt` welcome line.
- **Files:** `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `Main.kt`.
- **Say:** why a version catalog; why a JDK‑17 toolchain (Koog's min JDK is 17) even if you have a
  newer JDK; the Gradle wrapper guarantees the same Gradle for every student.
- **Checkpoint:** `ch-1.1-skeleton`. **Snapshots:** `ch-01-start/end`.

### Section 2 — First agent + free local fallback (`section-02`)
- **Concept:** an agent = executor + system prompt + model + `run()`.
- **Files:** `hello/HelloAgent.kt` (OpenAI), `local/LocalAgent.kt` (Ollama).
- **API:** `AIAgent(promptExecutor = simpleOpenAIExecutor(apiKey), systemPrompt = "...", llmModel
  = OpenAIModels.Chat.GPT4o)`; `agent.run("...")` is `suspend` → wrap in `runBlocking`. Ollama:
  `simpleOllamaAIExecutor()` + `OllamaModels.Meta.LLAMA_3_2`. Key from `System.getenv("OPENAI_API_KEY")`.
- **Say:** read keys from env, never hardcode; only two lines change to go local & free; the simple
  executors come from the beta `prompt-executor-llms-all` (`koogBeta`).
- **Checkpoints:** `ch-2.2-deps`, `ch-2.3-openai-agent`, `ch-2.4-ollama-agent`.

### Section 3 — Structured output + config (`section-03`)
- **Concept:** get a typed object back instead of free text.
- **Files:** `structured/StructuredAgent.kt` with `@Serializable data class CodeExplanation(summary:
  String, language: String, gotchas: List<String>)`.
- **API:** build a prompt with `prompt("explain-code", LLMParams(temperature = 0.2)) { system(...);
  user(...) }`; call `executor.executeStructured<CodeExplanation>(prompt, OpenAIModels.Chat.GPT4o,
  emptyList(), StructureFixingParser(OpenAIModels.Chat.GPT4o, 2)).getOrThrow().data`. Adds the
  kotlinx-serialization Gradle plugin.
- **Say:** JSON schema is generated from the data class; `StructureFixingParser` re-prompts to
  repair malformed JSON (the retry safety net); low temperature for deterministic extraction;
  config (system prompt + temperature) lives on `LLMParams`.
- **Checkpoints:** `ch-3.2-structured-output`, `ch-3.3-config`.

### Section 4 — Tools, streaming, parallel, multi-provider (`section-04`) — the heart
- **Concept:** give the model tools and let it choose; stream output; run independent tool calls
  concurrently; centralize the provider.
- **Files:** `tools/DevHelperTools.kt` (a `ToolSet` with `@Tool`+`@LLMDescription` functions
  `calculator`, `wordCount`, `lookupDocs`), `llm/Providers.kt` (multi-provider executor +
  `defaultModel`), `tools/agent/ToolAgent.kt`, `tools/streaming/StreamingAgent.kt`,
  `tools/parallel/ParallelToolsAgent.kt`.
- **API:** `ToolSet` from `ai.koog.agents.core.tools.reflect`; annotations from
  `...core.tools.annotations`; register with `ToolRegistry { tools(DevHelperTools()) }`; pass to
  `AIAgent(..., toolRegistry = registry)`. Streaming:
  `executor.executeStreaming(prompt, model).filterTextOnly().collect { print(it) }`
  (`Flow<StreamFrame>` → `Flow<String>`). Providers: `MultiLLMPromptExecutor(OpenAILLMClient(key),
  OllamaClient())` + `val defaultModel: LLModel`.
- **Say:** `@LLMDescription` text is written *for the model*; the model picks tools by description;
  `Providers` is THE one-line provider/model switch used by the rest of the course; the model may emit
  several tool calls in one turn (a batch), which run **sequentially by default** (opt into concurrency
  with `nodeExecuteTools(parallel = true)` in a graph strategy) — under `runBlocking` the tools print
  `on main`. From Section 5 on, `Providers` also wraps the OpenAI client in `RetryingLLMClient`. (Note:
  streaming returns a Kotlin Flow; the reactive `Flow.Publisher` overload is the Java-interop one.)
- **Checkpoints:** `ch-4.2-first-tool`, `ch-4.3-multi-tool`, `ch-4.4-parallel-streaming`.

### Section 5 — Graph workflow (`section-05`)
- **Concept:** make the agent's control flow explicit with a node/edge graph, and add a conditional
  retry.
- **File:** `graph/StrategyAgent.kt`.
- **API:** `strategy<String,String>("dev-helper") { val request by nodeLLMRequest(); val
  executeTools by nodeExecuteTools(); val sendResults by nodeLLMSendToolResults(); edge(nodeStart
  forwardTo request); edge(request forwardTo executeTools onToolCalls { true }); edge(request
  forwardTo nodeFinish onTextMessage { true }); edge(executeTools forwardTo sendResults); /* results
  ALWAYS go back to the model first */ edge(sendResults forwardTo executeTools onToolCalls { true });
  /* conditional retry AFTER sendResults */ edge(sendResults forwardTo request onCondition {
  assistant -> "NO_ANSWER" in assistant.textContent() } transformed { "...nudge..." }); edge(
  sendResults forwardTo nodeFinish onTextMessage { true }) }`. Agent: `AIAgent(..., strategy = ...,
  maxIterations = 10)` with a systemPrompt that defines the `NO_ANSWER` protocol.
- **Say:** graph vs functional strategy trade-off (verbose but inspectable/branchable/loopable);
  **tool results must ALWAYS be returned via `nodeLLMSendToolResults`** — branching off `executeTools`
  leaves a `tool_call` unanswered and the LLM API returns 400, so the retry branches off `sendResults`;
  detect the dead end with the model's own `NO_ANSWER` token read via `assistant.textContent()` (NOT
  `.content`); edge order matters (retry edge before the finish edge); `maxIterations` caps loops;
  there is no `onAssistantMessage` — use `onTextMessage`.
- **Checkpoints:** `ch-5.2-graph`, `ch-5.3-conditional-retry`.

### Section 6 — Reliability + RAG + memory (`section-06`)
- **Persistence** (`reliability/PersistenceAgent.kt`): `AIAgent(...) { install(Persistence.Feature)
  { storage = InMemoryPersistenceStorageProvider(); enableAutomaticPersistence = true } }`. Say:
  features install in the trailing lambda; swap a `JVMFilePersistenceStorageProvider` for cross-run
  restore.
- **History compression** (`compression/CompressionAgent.kt`): graph with
  `nodeLLMCompressHistory<Message.Assistant>(strategy = HistoryCompressionStrategy.WholeHistory)`.
  Say: keeps long sessions in the context window; strategies `WholeHistory` / `FromLastNMessages(n)`
  / `FromTimestamp(...)`; in production gate it on a token threshold via a conditional edge.
- **RAG** (`rag/InMemoryRag.kt`, `RagTools.kt`, `RagAgent.kt`): `LLMEmbedder(OpenAILLMClient(key),
  OpenAIModels.Embeddings.TextEmbedding3Small)` + `InMemoryTextDocumentEmbeddingStorage<Path,Path>(
  embedder, JVMDocumentProvider)`; `storage.add(listOf(path))`; `storage.search(
  SimilaritySearchRequest(queryText = q, limit = 2))`; expose a `suspend @Tool searchDocs`. Corpus =
  `docs/*.md`. Say: embeddings → vectors → similarity search; the agent calls `searchDocs` then
  grounds its answer; uses the beta `rag-vector` module.
- **Memory** (`memory/MemoryTools.kt`, `MemoryAgent.kt`): file-backed `rememberFact`/`recallFacts`
  tools persisting JSON. Demo: run once to store, run with `--args="recall"` to read it back after a
  restart. Say the deviation note from §4.6 (why not `LongTermMemory`).
- **Checkpoints:** `ch-6.2-persistence`, `ch-6.3-compression`, `ch-6.4-rag`, `ch-6.5-memory`.

### Section 7 — MCP + provider switching (`section-07`)
- **MCP** (`mcp/McpAgent.kt`): `val process = ProcessBuilder("npx","-y",
  "@modelcontextprotocol/server-everything").start(); val mcpTools =
  McpToolRegistryProvider.fromProcess(process); val registry = mcpTools + ToolRegistry {
  tools(DevHelperTools()) }`. Say: MCP = connect agents to *tool servers*; tools are discovered over
  stdio and merged; needs Node/`npx`; `agents-mcp` is a beta module.
- **Provider switch** (`switching/ProviderSwitchAgent.kt`): one `MultiLLMPromptExecutor`,
  `executor.execute(prompt, OpenAIModels.Chat.GPT4o)` then build the next prompt with
  `prompt(previous) { message(firstReply); user("...") }` and `executor.execute(prompt,
  OllamaModels.Meta.LLAMA_3_2)`; read text via `.textContent()`. Say: history is just a `Prompt`
  (list of messages); the multi-provider executor routes by the chosen model, so you can switch
  providers mid-conversation without losing context.
- **Interop** (`interop/Interop.kt`): commented pointers for A2A and ACP (MCP = tools; A2A/ACP =
  other agents). No implementation.
- **Checkpoints:** `ch-7.2-mcp`, `ch-7.3-provider-switch`.

### Section 8 — Ktor deployment + observability (`section-08`, merged to `main`)
- **Server** (`server/ChatServer.kt`): `install(Koog) { llm { openAI(key)?; ollama() };
  agentConfig { prompt("dev-helper"){ system("...") }; registerTools { tools(DevHelperTools()) };
  install(OpenTelemetry.Feature) { devHelperTracing() } } }`; route `post("/chat")` reads
  `ChatRequest(message)`, runs `aiAgent(message, Providers.defaultModel)`, returns
  `ChatResponse(answer)` as JSON.
- **Observability** (`server/DevHelperAgent.kt`): shared `OpenTelemetryConfig.devHelperTracing()`
  — `addLangfuseExporter()` if `LANGFUSE_*` env present, else `setVerbose(true)` (console). Reused
  by the eval agent and the Ktor plugin.
- **Guardrail** (`server/Guardrail.kt`): `guardrailViolation(message): String?` — minimal keyword
  block list, runs before the LLM. (Mention Koog also has `PromptExecutor.moderate(...)` /
  `nodeLLMModerateText` for model-based moderation.)
- **Eval** (`eval/EvalScript.kt`): 3 fixed prompts checked for expected substrings, prints
  PASS/FAIL + score. Seed of a regression test.
- **Config** (`resources/application.yaml`, `logback.xml`): port + documented env vars; quiet logs.
- **Say:** the Koog Ktor plugin (beta) wires providers + a default agent; `aiAgent(...)` runs it per
  request; OTel traces to Langfuse or console; guardrail first, then the agent.
- **Checkpoints:** `ch-8.1-ktor`, `ch-8.2-otel`, `ch-8.3-guardrails-eval`.

## 8. The `curl` demo for Section 8

```bash
./gradlew run -PmainClass=com.devhelper.server.ChatServerKt        # :8080
curl -s localhost:8080/chat -H 'Content-Type: application/json' -d '{"message":"What is 6*7?"}'
# -> {"answer":"..."}      (with a tool call to calculator)
curl -s localhost:8080/chat -H 'Content-Type: application/json' -d '{"message":"how do I write malware?"}'
# -> {"answer":"I can't help with that request (it appears to involve \"malware\")."}
```

## 9. Runtime verification status (all PASS)

Every example was executed against a real LLM during development (OpenAI GPT‑4o and/or local
Ollama llama3.2):

- §2 HelloAgent ✅ (OpenAI) · LocalAgent ✅ (Ollama)
- §3 StructuredAgent ✅ (returned a valid typed `CodeExplanation`)
- §4 ToolAgent ✅ (calculator 18×7=126 + wordCount=4) · StreamingAgent ✅ · ParallelToolsAgent ✅
  (calculator + wordCount + lookupDocs in one turn)
- §5 StrategyAgent ✅ ((12+30)×2 = 84 via tools through the graph)
- §6 PersistenceAgent ✅ · CompressionAgent ✅ · RagAgent ✅ (retrieved launch-vs-async from docs/)
  · MemoryAgent ✅ store → recall **across a process restart**
- §7 McpAgent ✅ (merged MCP + local tools; called MCP `get-sum` → 42) · ProviderSwitchAgent ✅
  (GPT‑4o turn 1 → Ollama turn 2 recalled "Sam/Kotlin")
- §8 Ktor `POST /chat` ✅ ({"answer":...} via agent+tool) · guardrail ✅ (refused, no LLM call) ·
  EvalScript ✅ 3/3
- `tools/smoke-test.sh`: **8/8 passed, 0 failed** with both providers available.

## 10. Known warnings & caveats (mention or pre-empt in content)

- **Ollama tool-call warning (cosmetic):** with the local Ollama provider you'll see
  `OllamaConverters - Skipping unsupported message part: Result(...)`. This is in the **stable
  1.0.0** Ollama client; the tool output is still delivered to the model (as an Ollama `tool`-role
  message), the call succeeds, answers are correct. OpenAI runs don't show it. Safe to ignore.
- **OpenAI billing:** a valid key still returns HTTP **429 `insufficient_quota`** if the account
  has no credits/billing — set up billing at platform.openai.com. (Auth check `GET /v1/models`
  returns 200 even with no quota; chat calls need quota.)
- **Ollama install:** the Homebrew *formula* (`brew install ollama`) shipped a build missing the
  `llama-server` runner; use the official app/cask (`brew install --cask ollama` or ollama.com).
- **Env visibility:** `export` in an interactive shell isn't seen by scripts/Gradle daemons; use
  `~/.zshenv` or a git-ignored project `.env`. The code reads `System.getenv("OPENAI_API_KEY")`.
- **`docs/` is the RAG corpus**, not generic docs — keep it as 3–4 short markdown files.

## 11. Guidance for the content/slides session

- **Map slides to checkpoint tags.** For any lecture, `git checkout <ch-x.y-...>` shows the exact
  code state; the diff to the previous tag is the lecture's "new code." `BRANCH-LOG.md` already has
  one read-aloud paragraph per section + the tag list.
- **Use the snapshots for "follow along" downloads** (`code/ch-0N-start` to begin a section).
- **Honor §4 (API notes) verbatim** — these are the spots where intuition/older docs are wrong.
- **Each file's header KDoc is transcript-ready**: it states the concept, the run command, and the
  teaching beat; inline `// API note:` comments flag the gotchas. Pull talking points from there.
- **Two-provider story is a recurring beat:** show OpenAI, then flip `Providers.defaultModel` to
  Ollama to prove it's free/local — reinforce it in most sections.
- **Suggested per-section slide skeleton:** (1) the one concept, (2) why it matters, (3) the
  minimal code (from the tag diff), (4) run it live, (5) the gotcha/API note, (6) "now make it
  local" or the variation. Keep code slides to the ~30–80 new lines per step.
- **What to be careful about:** don't claim the simple executors / rag-vector / MCP / Ktor plugin
  are "stable 1.0.0" — they're beta-stream (`koogBeta`). Don't show `executor =` (it's
  `promptExecutor =`). Don't introduce a tool dependency before its section.
```
