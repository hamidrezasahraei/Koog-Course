# Dev Helper — Course API/Behavior Audit

Read-and-verify audit of the dev-helper Koog project. No source files were modified and no commits
were made; the only file created is this report. Verification used `javap` against the project's
actual resolved jars, the real Kotlin **2.3.10** compiler (from the Gradle cache) on `/tmp` scratch
files, and live runs on OpenAI GPT‑4o + local Ollama llama3.2.

- **Koog versions (from `gradle/libs.versions.toml`):** `koog = "1.0.0"` (core/features, stable),
  `koogBeta = "1.0.0-beta-preview7"` (simple executors, rag-vector, MCP, Ktor plugin).
- **Verification classpath:** `build/install/dev-helper/lib/*` (the project's resolved jars).
- **Current git state when audited:** branch **`section-05`** checked out, with two **uncommitted**
  modifications already in the working tree (`StrategyAgent.kt`, `DevHelperTools.kt`) — these are the
  in-progress retry fix being audited; they were present before this audit and were left untouched.

## Summary

| Item | Verdict | Confidence |
|---|---|---|
| A1 | Param is **`promptExecutor`**; loop cap is **`maxIterations` (Int, default 50)**; `AIAgentConfig` uses **`maxAgentIterations`** | Confirmed-by-compile + source |
| A2 | `@Tool`/`@LLMDescription`/`ToolSet` import paths as claimed; `ToolRegistry { tools(X()) }` works | Confirmed-by-compile |
| A3 | `executeStreaming(prompt,model)` → `Flow<StreamFrame>`, **non-suspend**; `filterTextOnly()` → `Flow<String>` | Confirmed-by-source + compile |
| B1 | `nodeLLMRequest`, `nodeExecuteTools`, `nodeLLMSendToolResults` exist; **no** `nodeExecuteMultipleTools` / `nodeLLMSendMultipleToolResults` / `nodeLLMRequestMultiple`; project uses the three | Confirmed-by-source |
| B2 | `forwardTo`, `onToolCalls`, `onTextMessage`, `onCondition`, `transformed` exist; **`onAssistantMessage` does NOT exist** | Confirmed-by-compile + source |
| B3 | `assistant` is `Message.Assistant`; **`.content` does NOT resolve**; correct accessor is **`.textContent(): String`** | Confirmed-by-compile |
| B4 | Parallel opt-in is **`nodeExecuteTools(parallel = true)`** (default `false`); **no** `nodeExecuteMultipleTools`; **no** SEQUENTIAL/PARALLEL enum; only `singleRunStrategyWithHistoryCompression(...)` exists | Confirmed-by-compile + source |
| C1 | Minimal retry-**after-`sendToolResults`** graph **compiles**; exact syntax below | Confirmed-by-compile |
| C2 | A throwing `@Tool` is **captured** as a tool result (run continues); an `"ERROR:"` string is a normal result | Confirmed-by-experiment + source |
| D1 | `RetryingLLMClient(client)` single-arg **works**; wraps into `MultiLLMPromptExecutor`; default `RetryConfig.DEFAULT.maxAttempts = 3` | Confirmed-by-compile + run |
| E1 | Working-tree (fixed) `StrategyAgentKt` runs clean (exit 0, **no 400**); the committed version still contains the bug | Confirmed-by-run + source |
| E2 | **The `executeTools forwardTo request` bug IS present in every committed ref** (section-05…08, main) **and in the committed snapshots**; the fix is only in the uncommitted working tree; `BRANCH-LOG.md` §5 also still describes the old approach | Confirmed-by-source |
| E3 | 16 main-bearing example files (listed) | Confirmed-by-source |
| F1 | Clean compile — no warnings/deprecations | Confirmed-by-compile |
| F2 | Doc drift + other notes (BRANCH-LOG/PROJECT-REPORT describe the old retry; `lookupDocs` now returns `""`) | Confirmed-by-source |

---

## A. Tool & agent API

### A1 — AIAgent constructor parameters
**Answer.** The parameter is **`promptExecutor`** (not `executor`). The loop cap on the factory is
**`maxIterations: Int`, default `50`**. The lower-level **`AIAgentConfig` uses `maxAgentIterations`**
(different name) with a "must be greater than 0" validation.

**Exact signature** (declaring class `ai.koog.agents.core.agent.AIAgentFactoryKt`; graph + `LLModel`
overload, Kotlin names from the compiler's candidate list, types from `javap`):
```kotlin
fun AIAgent(
    promptExecutor: PromptExecutor,
    llmModel: LLModel,
    strategy: AIAgentGraphStrategy<Input, Output>,   // present only on the strategy overloads
    toolRegistry: ToolRegistry = ToolRegistry.EMPTY,
    systemPrompt: String? = ...,
    temperature: Double? = ...,
    maxIterations: Int = 50,
    responseProcessor: ResponseProcessor? = ...,
    id: String? = ...,
    clock: KoogClock = ...,
    installFeatures: GraphAIAgent.FeatureContext.() -> Unit = {},
): GraphAIAgent<Input, Output>
```
There are 8 factory overloads total: {graph, functional, planner} × {with/without explicit strategy},
plus two that take an `AIAgentConfig` instead of `(llmModel, …, maxIterations, …)`:
```kotlin
fun AIAgent(promptExecutor: PromptExecutor, agentConfig: AIAgentConfig, [strategy,]
            toolRegistry: ToolRegistry = ..., id: String? = ..., clock: KoogClock = ...,
            installFeatures: ... = {}): GraphAIAgent<…>
```
`AIAgentConfig` exposes `getMaxAgentIterations(): Int`.

**Evidence.** `javap ai.koog.agents.core.agent.AIAgentFactoryKt` (8 `AIAgent(...)` statics; the
`LLModel` overloads carry an `int` = `maxIterations`); `javap -c AIAgentFactoryKt` shows `bipush 50`
as the int default in the `$default` synthetic (×3, one per `LLModel` overload);
`javap ai.koog.agents.core.agent.config.AIAgentConfig` → `public final int getMaxAgentIterations()`
and `-c` shows the literal `"maxAgentIterations must be greater than 0"`. The project uses
`promptExecutor = ...` and `maxIterations = 10` in `graph/StrategyAgent.kt` and compiles.
**Confidence: Confirmed-by-compile (param names) + Confirmed-by-source (defaults/bytecode).**

### A2 — @Tool / @LLMDescription / ToolSet
**Answer.** Confirmed. A `class X : ToolSet` with `@Tool`-annotated methods registers via
`ToolRegistry { tools(X()) }`.

**Exact symbols / imports:**
```kotlin
import ai.koog.agents.core.tools.annotations.Tool        // @Tool  (has customName(): String)
import ai.koog.agents.core.tools.annotations.LLMDescription // @LLMDescription (value(): String)
import ai.koog.agents.core.tools.reflect.ToolSet         // marker interface
import ai.koog.agents.core.tools.ToolRegistry            // ToolRegistry { tools(toolSet) }
```
`ToolRegistryBuilder.tools(ToolSet)` and `ToolRegistry(builder: ToolRegistryBuilder.() -> Unit)` both
exist.

**Evidence.** `javap` of those classes; and a `/tmp` scratch `class BoomTools : ToolSet { @Tool
@LLMDescription(...) fun boom(...) }` + `ToolRegistry { tools(BoomTools()) }` compiled with the 2.3.10
compiler and ran. Also `tools/DevHelperTools.kt` uses exactly these and compiles.
**Confidence: Confirmed-by-compile.**

### A3 — Streaming
**Answer.** `executor.executeStreaming(prompt, model)` returns a **Kotlin `Flow<StreamFrame>`** and is
**NOT `suspend`** (no `Continuation` parameter; it returns the Flow directly). `filterTextOnly()`
turns it into a `Flow<String>`.

**Exact signatures / imports:**
```kotlin
// ai.koog.prompt.executor.model.PromptExecutorAPI
fun executeStreaming(prompt: Prompt, model: LLModel, tools: List<ToolDescriptor> = emptyList()): Flow<StreamFrame>
// ai.koog.prompt.streaming  (StreamFrameFlowExtKt)
import ai.koog.prompt.streaming.filterTextOnly
fun Flow<StreamFrame>.filterTextOnly(): Flow<String>
```
(`StreamFrame` is sealed: `TextDelta`, `TextComplete`, `ToolCallDelta/Complete`, `Reasoning*`, `End`.)
Note: there is **also** a separate Java-interop overload returning `java.util.concurrent.Flow.Publisher`
— ignore it in Kotlin.

**Evidence.** `javap PromptExecutorAPI` (`kotlinx.coroutines.flow.Flow executeStreaming(Prompt, LLModel,
List)`, no `Continuation`); `javap StreamFrameFlowExtKt` (`Flow<String> filterTextOnly(Flow<? extends
StreamFrame>)`); `tools/streaming/StreamingAgent.kt` uses `.executeStreaming(...).filterTextOnly().collect{}`
and compiles. **Confidence: Confirmed-by-source + compile.**

## B. Graph / strategy API

### B1 — Node factories
**Answer.** `nodeLLMRequest`, `nodeExecuteTools`, `nodeLLMSendToolResults` all exist. There is **no**
`nodeExecuteMultipleTools`, **no** `nodeLLMSendMultipleToolResults`, **no** `nodeLLMRequestMultiple`.
Variants that DO exist: `nodeExecuteSingleTool`; and `*MultipleChoices` / `*ForceOneTool` /
`*OnlyCallingTools` / `*Streaming` / `*WithoutTools` for `nodeLLMRequest` and `nodeLLMSendToolResults`.
The project uses the three plain ones.

**Exact (package `ai.koog.agents.core.dsl.extension`, file `AIAgentNodesKt`):**
```kotlin
fun nodeLLMRequest(name: String = "..."): AIAgentNodeDelegate<String, Message.Assistant>
fun nodeExecuteTools(name: String = "...", parallel: Boolean = false): AIAgentNodeDelegate<ToolCalls, ReceivedToolResults>
fun nodeLLMSendToolResults(name: String = "..."): AIAgentNodeDelegate<ReceivedToolResults, Message.Assistant>
```
**Evidence.** Enumerated node names from `javap AIAgentNodesKt` (the only `nodeExecute*` are
`nodeExecuteTools` and `nodeExecuteSingleTool`); `graph/StrategyAgent.kt` lines 35–37 import and use the
three. **Confidence: Confirmed-by-source.**

### B2 — Edge DSL + `onAssistantMessage`
**Answer.** `forwardTo`, `onToolCalls`, `onTextMessage`, `onCondition`, `transformed` all exist.
**`onAssistantMessage` does NOT exist** on this version — route the model's final text with
`onTextMessage`.

**Exact symbols:**
- `forwardTo` — infix member of `ai.koog.agents.core.agent.entity.AIAgentNodeBase`:
  `infix fun <O> forwardTo(node: AIAgentNodeBase<in O, *>): AIAgentEdgeBuilderIntermediate<TOutput, TOutput, O>`
- `onToolCalls`, `onTextMessage` — `ai.koog.agents.core.dsl.extension.AIAgentEdgesKt`
  (`onToolCalls { (MessagePart.Tool.Call) -> Boolean }` → intermediate of `ToolCalls`;
  `onTextMessage { (MessagePart.Text) -> Boolean }` → intermediate of `String`).
- `onCondition`, `transformed` — members of `AIAgentEdgeBuilderIntermediateBase`
  (`onCondition { (IntermediateOutput) -> Boolean }`, `transformed { (IntermediateOutput) -> New }`).
- Also present: `onToolCall`, `onMessageParts`, `onIsInstance`, `onFailure`, `onSuccessful`,
  `asUserMessage`, `asToolResultMessage`. **No `onAssistantMessage`.**

**Evidence.** `javap AIAgentEdgesKt` (the `on*` list contains no `onAssistantMessage`);
`grep -arl onAssistantMessage build/install/dev-helper/lib/*.jar` → no matches; the C1 scratch using
`forwardTo/onToolCalls/onTextMessage/onCondition/transformed` compiled. **Confidence: Confirmed-by-compile
+ source.**

### B3 — Assistant message content accessor
**Answer.** On an edge leaving `nodeLLMSendToolResults`, the lambda value is of type
**`ai.koog.prompt.message.Message.Assistant`**. **`.content` does NOT resolve.** The correct accessor is
**`.textContent()`** (returns `String`); there is also `textContent(separator: String): String`.

**Exact signature** (declared on `ai.koog.prompt.message.Message`, inherited by `Message.Assistant`):
```kotlin
fun textContent(): String
fun textContent(separator: String): String
```
`Message.Assistant` has **no** `getContent()` / `content` property.

**Evidence.** `javap Message$Assistant` shows no `getContent`; `javap Message` shows `textContent()`.
A `/tmp` scratch with `onCondition { a -> "x" in a.content }` **failed to compile**:
`error: unresolved reference 'content'`. The same scratch with `a.textContent()` compiled.
`graph/StrategyAgent.kt` (working tree) uses `assistant.textContent()`.
**Confidence: Confirmed-by-compile (the negative `.content` and the positive `.textContent()`).**

### B4 — Parallel tool execution / singleRunStrategy
**Answer.** Parallelism is opt-in via **`nodeExecuteTools(parallel = true)`** (parameter name
**`parallel`**, type `Boolean`, default `false`). There is **no** `nodeExecuteMultipleTools` and **no**
`parallelTools` parameter. There is **no** SEQUENTIAL/PARALLEL enum: `ToolCalls`
(`ai.koog.agents.core.dsl.extension.ToolCalls`) is a **data class wrapping `List<MessagePart.Tool.Call>`**,
not a mode enum. The only single-run helper found is
`singleRunStrategyWithHistoryCompression(config: HistoryCompressionConfig, parallel?: Boolean)`
(no plain `singleRunStrategy(toolCalls = …)` factory with a mode argument).

**Evidence (compile tests with the real 2.3.10 compiler against the project classpath):**
- `nodeExecuteTools(parallel = true)` → **compiles**.
- `nodeExecuteTools(parallelTools = true)` → `error: no parameter with name 'parallelTools' found.`
- `javap AIAgentNodesKt` → `nodeExecuteTools(java.lang.String, boolean)` (2nd param is the parallel flag).
- `javap` finds only `SingleRunStrategyWithHistoryCompressionKt.singleRunStrategyWithHistoryCompression(
  HistoryCompressionConfig, boolean)`; `ToolCalls` is `class ToolCalls(List<MessagePart.Tool.Call>)`;
  no `SEQUENTIAL`/`PARALLEL` symbols in the agents jars.
**Confidence: Confirmed-by-compile + source.**

## C. Section 5 retry pattern

### C1 — Minimal retry graph (branch AFTER sendToolResults) — does it compile?
**Answer.** **Yes, it compiles** with the real 2.3.10 compiler. The working syntax is below; the key
points are (i) `executeTools` ALWAYS flows into `sendResults`, (ii) the retry/finish branches hang off
`sendResults`, (iii) the assistant accessor is **`.textContent()`**, and (iv) the ordering is
`forwardTo … onCondition { … } transformed { … }` (condition first, then transform), with the
conditional retry edge declared **before** the plain `onTextMessage`→finish edge so it wins.

**Exact compiling shape** (verified `/tmp` scratch; identical in shape to the working-tree
`graph/StrategyAgent.kt`):
```kotlin
val s = strategy<String, String>("audit") {
    val request by nodeLLMRequest()
    val executeTools by nodeExecuteTools()
    val sendResults by nodeLLMSendToolResults()

    edge(nodeStart forwardTo request)
    edge(request forwardTo executeTools onToolCalls { true })
    edge(request forwardTo nodeFinish onTextMessage { true })

    edge(executeTools forwardTo sendResults)                          // results ALWAYS go back first
    edge(sendResults forwardTo executeTools onToolCalls { true })     // wants more tools -> loop
    edge(sendResults forwardTo request                               // dead-end -> retry with a nudge
            onCondition { assistant -> "NO_ANSWER" in assistant.textContent() }
            transformed { "…nudge string…" })
    edge(sendResults forwardTo nodeFinish onTextMessage { true })     // normal finish
}
```
No signature from the task description had to change (the description matched the real API). Scratch file
created under `/tmp` and deleted. **Confidence: Confirmed-by-compile.**

### C2 — Tool failure semantics (throw vs `"ERROR:"` string)
**Answer.** A `@Tool` that **throws** (e.g. `error("boom!")`) does **NOT** crash the agent run. Koog
**captures** the exception as a tool result (kind `Failure`) and feeds it back to the model, which
continues; `agent.run(...)` returns normally. A tool that **returns an `"ERROR: …"` string** is just an
ordinary successful tool result (kind `Success`) whose text happens to say "ERROR"; it is likewise passed
to the model and the run continues. Net: **both are non-fatal**; the only difference is the result *kind*
(`ToolResultKind.Failure` vs `Success`), observable via `onFailure` / `onSuccessful` edges.

**Evidence (experiment, Ollama):** a `/tmp` agent with `@Tool fun boom(...) = error("boom! got=$x")`
prompted to call it →
`BOOM_RESULT> RETURNED (exception captured by framework): It looks like the Boom Tool had an issue …
"got=hi" …` (i.e. `agent.run` returned; no exception propagated; the model even saw the error text).
**Source corroboration:** `ai.koog.agents.core.environment.ToolResultKind` is a sealed type with
`Success` / `Failure` / `ValidationError`; `ReceivedToolResult.resultKind`; `SafeTool$Result` and the
`onFailure`/`onSuccessful` edge operators exist. **Confidence: Confirmed-by-experiment + source.**

## D. RetryingLLMClient

### D1 — Existence, single-arg constructor, wrapping, defaults
**Answer.** `RetryingLLMClient` exists. **`RetryingLLMClient(OpenAILLMClient(key))` works with a single
argument** (a `RetryConfig` is optional, defaulting to `RetryConfig.DEFAULT`). It **wraps a client passed
into `MultiLLMPromptExecutor`**. Default `RetryConfig.DEFAULT.maxAttempts = 3`. Presets:
`DEFAULT`, `CONSERVATIVE`, `AGGRESSIVE`, `PRODUCTION`, `DISABLED`.

**Exact signatures (`ai.koog.prompt.executor.clients.retry`):**
```kotlin
import ai.koog.prompt.executor.clients.retry.RetryingLLMClient
import ai.koog.prompt.executor.clients.retry.RetryConfig
class RetryingLLMClient(client: LLMClient, config: RetryConfig = RetryConfig.DEFAULT) : LLMClient
class RetryConfig(maxAttempts: Int, /* initialDelayMs */ Long, /* maxDelayMs */ Long,
                  /* backoffMultiplier */ Double, /* jitterFactor */ Double,
                  retryablePatterns: List<RetryablePattern>, retryAfterExtractor: RetryAfterExtractor)
// RetryConfig.DEFAULT, .CONSERVATIVE, .AGGRESSIVE, .PRODUCTION, .DISABLED
```

**Evidence.** `javap` shows `RetryingLLMClient(LLMClient)`, `RetryingLLMClient(LLMClient, RetryConfig)`,
and the `RetryConfig` presets. A `/tmp` scratch compiled+ran:
`RetryConfig.DEFAULT.maxAttempts = 3`; `RetryingLLMClient single-arg OK: true`; and
`MultiLLMPromptExecutor(RetryingLLMClient(OpenAILLMClient("k")))` compiled and constructed
(`wrapped into MultiLLMPromptExecutor: true`). **Confidence: Confirmed-by-compile + run.**

## E. Existing project correctness

### E1 — Does it compile & run? Outcome of `StrategyAgentKt`
**Answer.** The project **compiles** (`./gradlew clean compileKotlin` → BUILD SUCCESSFUL, no warnings).
Running the **working-tree** `StrategyAgentKt` (which contains the uncommitted fix) on OpenAI **succeeds,
no 400**:
```
[tool] lookupDocs("flux capacitors") on main
Agent: The lookup for "flux capacitors" came back empty. However, I can provide some information …
exit: 0
```
The **committed** version (HEAD/all refs) still routes `executeTools forwardTo request` and would
reproduce the OpenAI **400** (unanswered `tool_call`); it was not executed in order to preserve the
working tree, but the offending edge is confirmed present (see E2).
**Confidence: Confirmed-by-run (fixed) + Confirmed-by-source (committed bug).**

### E2 — Is the `executeTools forwardTo request` bug in the committed code?
**Answer.** **Yes — the bug is in every committed ref and in the committed snapshots.** The fix exists
**only in the uncommitted working tree.**

**Committed (HEAD = `section-05`, e2f34bc), the buggy edge:**
```kotlin
edge(
    executeTools forwardTo request                              // <-- BUG: leaves tool_call unanswered
        onCondition { results ->
            results.toolResults.isEmpty() ||
                results.toolResults.any { it.resultKind is ToolResultKind.Failure }
        }
        transformed { "The tools returned nothing useful. Re-think and try again, or answer directly." }
)
edge(executeTools forwardTo sendResults)
```
Bug present (`grep -c "executeTools forwardTo request"`): `section-05=1, section-06=1, section-07=1,
section-08=1, main=1`, and `main:code/ch-05-end/.../StrategyAgent.kt = 1` (snapshot). Working tree = `0`.

**Working tree (fixed), the corrected edges:**
```kotlin
edge(executeTools forwardTo sendResults)                        // results ALWAYS go back first
edge(sendResults forwardTo executeTools onToolCalls { true })
edge(sendResults forwardTo request
        onCondition { assistant -> "NO_ANSWER" in assistant.textContent() }
        transformed { "If a lookup came back empty, say so plainly and answer from what you already know. Do not output NO_ANSWER again." })
edge(sendResults forwardTo nodeFinish onTextMessage { true })
```
**`BRANCH-LOG.md` §5 is also stale** (still describes the old approach): lines 103–104 "*if
`nodeExecuteTools` returns empty results or a `ToolResultKind.Failure`, we loop back to the LLM*" and
line 113 "*conditional edge that loops on empty/failed tool results*". These describe the buggy
`executeTools`→`request` shape, not the corrected post-`sendResults` retry.
**Confidence: Confirmed-by-source.**

### E3 — Main-bearing example files (for `-PmainClass=` strings)
**Answer.** 16 files declare `fun main` (package → run string):

| File | mainClass |
|---|---|
| `com/devhelper/Main.kt` | `com.devhelper.MainKt` |
| `com/devhelper/hello/HelloAgent.kt` | `com.devhelper.hello.HelloAgentKt` |
| `com/devhelper/local/LocalAgent.kt` | `com.devhelper.local.LocalAgentKt` |
| `com/devhelper/structured/StructuredAgent.kt` | `com.devhelper.structured.StructuredAgentKt` |
| `com/devhelper/tools/agent/ToolAgent.kt` | `com.devhelper.tools.agent.ToolAgentKt` |
| `com/devhelper/tools/streaming/StreamingAgent.kt` | `com.devhelper.tools.streaming.StreamingAgentKt` |
| `com/devhelper/tools/parallel/ParallelToolsAgent.kt` | `com.devhelper.tools.parallel.ParallelToolsAgentKt` |
| `com/devhelper/graph/StrategyAgent.kt` | `com.devhelper.graph.StrategyAgentKt` |
| `com/devhelper/reliability/PersistenceAgent.kt` | `com.devhelper.reliability.PersistenceAgentKt` |
| `com/devhelper/compression/CompressionAgent.kt` | `com.devhelper.compression.CompressionAgentKt` |
| `com/devhelper/rag/RagAgent.kt` | `com.devhelper.rag.RagAgentKt` |
| `com/devhelper/memory/MemoryAgent.kt` | `com.devhelper.memory.MemoryAgentKt` |
| `com/devhelper/mcp/McpAgent.kt` | `com.devhelper.mcp.McpAgentKt` |
| `com/devhelper/switching/ProviderSwitchAgent.kt` | `com.devhelper.switching.ProviderSwitchAgentKt` |
| `com/devhelper/server/ChatServer.kt` | `com.devhelper.server.ChatServerKt` |
| `com/devhelper/eval/EvalScript.kt` | `com.devhelper.eval.EvalScriptKt` |

Non-main support files (no `fun main`): `tools/DevHelperTools.kt`, `llm/Providers.kt`,
`rag/RagTools.kt`, `rag/InMemoryRag.kt`, `memory/MemoryTools.kt`, `server/DevHelperAgent.kt`,
`server/Guardrail.kt`, `interop/Interop.kt`. **Confidence: Confirmed-by-source.**

## F. Anything else

### F1 — Deprecation / compiler warnings
**Answer.** `./gradlew clean compileKotlin` produces **no warnings and no deprecations**.
**Confidence: Confirmed-by-compile.**

### F2 — Other API-vs-tutorial differences & doc drift
- **`executor =` vs `promptExecutor =`** — common tutorials/older docs show `executor =`; this version is
  `promptExecutor =` (see A1).
- **Structured output** is `PromptExecutor.executeStructured<T>(...)` returning
  `Result<StructuredResponse<T>>` (read `.getOrThrow().data`) — not an agent-level call.
- **`Message.Assistant.content`** does not exist (use `textContent()`, see B3).
- **Doc drift to fix alongside the code:** `BRANCH-LOG.md` §5 (E2) and `PROJECT-REPORT.md` (its §4.4 and
  §7 "Section 5" describe the `executeTools forwardTo request` / `results.toolResults` retry, and §4.6
  notes memory) still describe the **old** retry pattern; they should be updated to the post-`sendResults`
  / `NO_ANSWER` + `textContent()` shape.
- **`DevHelperTools.lookupDocs`** (working tree) now returns `""` for unknown topics (an honest empty
  result) rather than the old `"No canned docs for '…'"` string — this is what drives the §5 dead-end
  path; the committed version still returns the canned string. (Both are uncommitted-vs-committed deltas.)
- **`maxIterations` (factory) vs `maxAgentIterations` (`AIAgentConfig`)** naming mismatch (A1) is a likely
  point of confusion for slides.

---

## Proposed fixes (Phase 2 — NOT applied here)

1. **Commit the working-tree retry fix** in `graph/StrategyAgent.kt` (and the `lookupDocs` → `""` change
   in `tools/DevHelperTools.kt`) so the committed §5 no longer 400s. The verified-compiling shape is in
   C1 / E2.
2. **Propagate the fix to the branch chain & snapshots.** All committed refs (`section-05` …
   `section-08`, `main`) and the `code/ch-0N-*` snapshots still contain the buggy edge; rewrite/replay
   the affected section commits and **regenerate the snapshots** from the corrected branches.
3. **Update `BRANCH-LOG.md` §5** (lines ~103–104, 113) to describe the corrected retry: results always
   go back via `nodeLLMSendToolResults`, and the retry branches off `sendResults` on a `NO_ANSWER` token
   read with `assistant.textContent()` — not "loops on empty/failed tool results."
4. **Update `PROJECT-REPORT.md`** (§4.4 and the Section 5 deep-dive) to the same corrected pattern, and
   note the `NO_ANSWER` protocol-token approach.
5. **Optional teaching additions** now verified to work on this version:
   `nodeExecuteTools(parallel = true)` for parallel tool execution, and
   `MultiLLMPromptExecutor(RetryingLLMClient(OpenAILLMClient(key)))` (default `maxAttempts = 3`) for
   transient-failure resilience.
6. **Slide accuracy guards:** use `promptExecutor =`, `maxIterations` (default 50) /
   `maxAgentIterations` on config, `textContent()` (never `.content`), `onTextMessage` (no
   `onAssistantMessage`), and `nodeExecuteTools(parallel = true)` (no `nodeExecuteMultipleTools` /
   `parallelTools`).
