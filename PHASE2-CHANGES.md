# Phase 2 — Applied Fixes + History Rewrite (summary)

All changes are **local**; nothing was pushed. Mechanism: **(i) in-place linear reconstruction**.
FIX 2/3 scope: **Section 5 only** (per decision). The §1–§4 history is untouched.

## Backup (created before any rewrite)
- Bundle (all refs): `~/dev-helper-backup-20260613-1322.bundle`
- Backup branches: `backup/pre-phase2-20260613-1527/<branch>` for every section branch + `main`
- Working-tree fix preserved at `/tmp/phase2-wip/` and canonical files at `/tmp/phase2-final/`

## What changed (the four fixes)
- **FIX 1 — `graph/StrategyAgent.kt`:** `executeTools` always `forwardTo sendResults`; the retry/finish
  branches hang off `sendResults`; conditional retry `sendResults forwardTo request onCondition {
  assistant -> "NO_ANSWER" in assistant.textContent() } transformed { … }` declared before the
  `onTextMessage`→`nodeFinish` edge; `maxIterations = 10`; systemPrompt defines the `NO_ANSWER` protocol.
- **FIX 2 — `tools/DevHelperTools.kt` `lookupDocs`:** unknown topic → `""`; new simulated-outage branch
  (`"down"/"outage"`) **returns** `"ERROR: documentation service is unavailable for '…'. Try again later."`
  (does NOT throw); `coroutine`/`koog` canned answers kept.
- **FIX 3 — `llm/Providers.kt`:** OpenAI client wrapped:
  `MultiLLMPromptExecutor(RetryingLLMClient(OpenAILLMClient(openAiKey)), OllamaClient())`
  (+ `import ai.koog.prompt.executor.clients.retry.RetryingLLMClient`). Default `RetryConfig.DEFAULT`
  (3 attempts). Every agent built from `Providers.executor` inherits it.
- **FIX 4 — docs:** `BRANCH-LOG.md` §5 rewritten (results always via `nodeLLMSendToolResults`; retry off
  `sendResults` on `NO_ANSWER` via `textContent()`; `lookupDocs` `""`/`"ERROR:"`; `maxIterations` cap;
  note on `nodeExecuteTools(parallel = true)` + `RetryingLLMClient`). `PROJECT-REPORT.md` §4.4 (parallel
  claim corrected: batch runs sequentially by default; opt in with `nodeExecuteTools(parallel = true)`)
  and the Section 5 deep-dive updated to the corrected retry.

## Propagation mechanism
Reconstructed the linear range **`ch-4.4` (8460a97, unchanged base) → `section-08`** with `git
commit-tree` (conflict-free), applying an idempotent transform per commit that overwrites
`StrategyAgent.kt` / `DevHelperTools.kt` / `Providers.kt` (only where they exist → §5+ only) and string-
rewrites the BRANCH-LOG §5 text. **11 commits rebuilt.** `main` was rebuilt as section-08′ + regenerated
snapshots + the corrected PROJECT-REPORT. Commit messages and per-section structure preserved; only
hashes changed.

## Branch refs moved (old → new tip)
| Branch | old | new |
|---|---|---|
| section-05 | e2f34bc | 13f097c |
| section-06 | 0ce46a1 | 75f903a |
| section-07 | 7115e4b | d379356 |
| section-08 | 670d284 | b6ac727 |
| main | 6370716 | deedc88 |
(`section-01 … section-04` unchanged.)

## Tags moved (old → new commit)
| Tag | old | new |
|---|---|---|
| ch-5.2-graph | 9ab5d5d | 7d626d8 |
| ch-5.3-conditional-retry | e2f34bc | 13f097c |
| ch-6.2-persistence | 2b9c9bd | 2e7844a |
| ch-6.3-compression | d9f1541 | 7d169ce |
| ch-6.4-rag | a026e45 | ab1fbbd |
| ch-6.5-memory | 0ce46a1 | 75f903a |
| ch-7.2-mcp | 27e069a | 134d69b |
| ch-7.3-provider-switch | 7115e4b | d379356 |
| ch-8.1-ktor | 581a425 | c56eee1 |
| ch-8.2-otel | 2b83b84 | 95045ee |
| ch-8.3-guardrails-eval | 670d284 | b6ac727 |
(`ch-1.1 … ch-4.4` unchanged.)

## Snapshots regenerated
All 16 `code/ch-0N-{start,end}` regenerated from the corrected branches (build artifacts excluded;
`.gitignore` present in each). §5+ snapshots now carry the fixes; §1–§4 snapshots are byte-identical to
before (scope = §5 only). Spot checks: `code/ch-05-end` bug-lines = 0; `code/ch-08-end` retry-wrap = 1;
`code/ch-04-end` retry-wrap = 0 (correctly unchanged).

## Verification gate — results
- **G1** `executeTools forwardTo request` across all branches + tags + `main` snapshots → **0** (incl.
  `ch-5.2-graph`, `ch-5.3-conditional-retry`).
- **G2** `Message.Assistant.content` usage in `src` → **0** (the only `.content` hit is the
  `ContentNegotiation` import; `StrategyAgent.kt` uses `textContent()`).
- **G3** `./gradlew clean compileKotlin` → **BUILD SUCCESSFUL, no warnings** on `section-05`,
  `section-08`, and `main`; `git status` clean on each.
- **G4** `run StrategyAgentKt` (flux-capacitors dead-end) on `main` → **exit 0, no 400**; model answers
  gracefully.
- **G5** `run ToolAgentKt` on `main` → works (`18 × 7 = 126`, 4 words) — confirms the `RetryingLLMClient`
  wrap is harmless.
- **G6** `section-05` / `section-08` compile standalone, clean tree, bug-lines = 0.

## Known follow-up (out of the chosen scope)
- **`tools/parallel/ParallelToolsAgent.kt` KDoc** still says the tools "interleave / run concurrently."
  This is a **§4 file**, and FIX 2/3 scope was **§5 only**, so it was intentionally **not** rewritten.
  Recommended separate §4 doc fix: batch of tool calls runs **sequentially by default**; opt into
  concurrency with `nodeExecuteTools(parallel = true)`; under `runBlocking` tools print `on main`.

## Push commands (run only after you approve — NOT executed)
No remote is currently configured. Add one, then force-update the rewritten refs:
```bash
git remote add origin <YOUR_REMOTE_URL>          # if not already set
git push origin main section-05 section-06 section-07 section-08 --force-with-lease
git push origin section-01 section-02 section-03 section-04          # unchanged, fast-forward/no-op
git push origin --tags --force                    # moved tags ch-5.2 … ch-8.3
```
Backups remain (`backup/pre-phase2-*` branches + the bundle) until you confirm and delete them.
