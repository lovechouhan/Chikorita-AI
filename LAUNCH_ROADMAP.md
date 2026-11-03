# JARVI — Private Beta Launch Roadmap

**Assessed:** 2026-08-25 · **Target:** private beta for invited friends/testers · **Frontend:** none yet

---

## Where you actually stand

The hard part is largely done. Your agent core — tool routing, the memory upsert with LLM-generated canonical keys, PDF RAG, query rewriting for follow-ups — is the part most people get wrong, and it's roughly 80% there. The memoryKey approach to deduping facts is a better answer to "user changed their mind" than pure vector similarity, and it works.

What's missing is nearly all of the product scaffolding around that core: there is no authentication, no UI, no deployment story, and documents aren't scoped per user. Those are well-understood problems with known solutions — no research required — but they add up.

**Honest estimate: ~35-40% of the way to a private beta.**

| Area | State | Remaining |
|---|---|---|
| Agent / tools / memory | Working | ~1 week of bug fixes |
| Multi-user safety | Not started | ~1.5 weeks |
| Frontend | Does not exist | ~2-3 weeks |
| Deploy / infra | Not started | ~1-1.5 weeks |
| Beta polish & trust | Not started | ~1 week |

**Full scope: 7-9 weeks** of evenings and weekends, or **4-5 weeks** full-time. There's an aggressive cut at the bottom that gets you to a usable beta in **~3 weeks full-time**.

---

## Phase 0 — Correctness blockers

These are bugs that will make the app visibly broken or lose user data. Do these first; several are minutes of work.

> **Progress 2026-08-25:** the first five items below are done. See `PHASE0_NOTES.md` for what changed and the **one manual DB step still required**.

- [x] **Login creates a brand-new user on every call.** `UserServices.createUser` saved unconditionally, so `/user/login` minted a fresh `userId` each time. Testers lost every stored memory when they logged in again — this defeated the entire product. Replaced with `loginOrRegister`, plus a unique constraint on `email`. **⚠ Requires a manual dedupe of the existing `user` table — see `PHASE0_NOTES.md`.** *(done)*
- [x] **Prompt file path won't resolve in a jar.** `ConversationRewriteService` asked for `classpath:prompts/...` but the folder is `Prompts/`. *(done)*
- [x] **Every turn writes two `ChatMessage` rows.** Now one row per exchange: `saveUserMessage` then `attachLLMResponse`. Rewrite also moved before the save so the rewriter no longer sees the current question in its own history. *(done)*
- [x] **Session titles persisted only by accident.** `setSessionTitle` relied on open-session-in-view flushing a dirty entity; now has an explicit `save()` and `@Transactional`. *(done)*
- [x] **Multipart upload limit was 1MB.** Now 25MB per file / 100MB per request, with a 413 handler instead of a generic 500. *(done)*
- [x] **Spring AI chat memory is wired but inert.** Fixed by splitting the Groq client in two: `groqAgent` (has `MessageChatMemoryAdvisor`, used by `AgentService`) and `groqAI` (stateless, used by rewrite/classification/document calls). Registering the advisor on the single shared client would have written those utility prompts into one shared `"default"` conversation. The rewrite pipeline is now off by default behind `jarvi.chat.rewrite-enabled`. **Reviewed, not yet compiled — and 4 follow-up findings are still open, see `PHASE0_NOTES.md` § "Open follow-ups".** *(done 2026-08-26)*
- [x] **Controllers return JPA entities directly.** Session and message endpoints now return explicit response DTOs, so serializing a session cannot traverse the bidirectional `messages` ↔ `session` graph. *(done 2026-09-27)*
- [x] **`similaritySearch("a")` is used as "list all documents"** in `getSources()`, `getStats()` and `sourceExists()`. A MySQL `stored_document` index now records filename and chunk count at ingestion; those operations no longer depend on relevance-search results. **Existing Chroma-only uploads must be cleared and re-uploaded once** so they enter the index. *(done 2026-09-27)*
- [x] **`clearDocs()` does nothing** — it now deletes every tracked source from Chroma and then removes its MySQL index rows. *(done 2026-09-27)*
- [x] **Stubbed session endpoints.** `GET /sessions/{sessionId}?userId=…` and `DELETE /sessions/{sessionId}?userId=…` are implemented. Deletion cascades database messages and clears the corresponding Spring AI conversation-memory window. *(done 2026-09-27)*

---

## Phase 1 — Multi-user safety

**This is the true gate on letting anyone else in.** Right now `userId` is an unauthenticated query parameter, so any tester can read and write any other tester's memories, chats and documents by changing a number. For friends this is embarrassing rather than catastrophic — but memories and uploaded PDFs are exactly the kind of personal data you shouldn't be casual with.

- [ ] **Add real authentication.** `User` has only `id`, `name`, `email` — no password field, no `spring-boot-starter-security` in the pom. Recommend **Google OAuth via Spring Security** over rolling your own passwords: less code, no password storage or reset flow, and testers already have Google accounts. *(~3-5 days)*
- [ ] **Derive `userId` from the authenticated principal, never from the request.** Remove every `@RequestParam Long userId`. *(folded into the above)*
- [ ] **Scope documents per user.** `DocumentRetrievalService` applies no filter and uploads store only `source` + `chunkNo` — so all testers share one document pool and can read each other's PDFs through the agent. Add `userId` to chunk metadata and a filter expression on retrieval, mirroring what `MemoryRetrievalService` already does correctly. *(~1 day)*
- [ ] **Fix the session IDOR.** `AgentService.chat(sessionId, ...)` derives `userId` from the session rather than checking that the caller owns it, so posting to a guessed integer ID writes into someone else's chat. *(~0.5 day)*
- [ ] **Decide what happens to `FolderWatcherService`.** It watches a hardcoded `D:/MemexDocs` and ingests into the shared global pool with no owner. On a hosted multi-user server this doesn't make sense — either drop it, or gate it to your own account as an admin ingest path. *(decision + ~0.5 day)*
- [ ] **Per-user rate limits and usage caps.** Groq and Tavily both cost money per call, and a tool-calling loop can burn through budget fast. Cap requests/day per user and add a max tool-iteration guard. *(~1 day)*
- [ ] **Validate uploads.** Enforce max file size, page count and real MIME type — not just a `.pdf` suffix. *(~0.5 day)*

---

## Phase 2 — Frontend

The single biggest chunk, since nothing exists yet.

- [ ] **Add a streaming endpoint.** `AgentService` uses `.call()`, which blocks until the full response is ready. With tool calls plus a rewrite hop, that's often 5-15 seconds of blank screen. Switch to `.stream()` over SSE — this is the difference between "feels broken" and "feels like ChatGPT," and it's cheap to do. *(~1-2 days)*
- [ ] **Configure CORS** for your frontend origin. *(~1 hour)*
- [ ] **Build the chat UI:** message list with markdown + code rendering, streaming token display, session sidebar with rename/delete, login screen. *(~1-1.5 weeks)*
- [ ] **Document manager:** upload with progress, list sources, delete. *(~2-3 days)*
- [ ] **Memory viewer.** Let users see and delete what JARVI has stored about them, outside of chat. For a product whose whole pitch is persistent memory, an inspectable memory list is a trust feature, not a nice-to-have — and your `listMemory` / `deleteMemory` services already back it. *(~2-3 days)*
- [ ] **Surface tool activity.** A small "searched the web" / "read your documents" indicator makes the agent legible and cuts "why did it say that" confusion. *(~1 day)*

---

## Phase 3 — Deployment

Currently there is no Dockerfile, no compose file, no CI config, no prod profile and no migrations.

- [ ] **Resolve the embedding-model question first — it shapes everything else.** You embed with Ollama `nomic-embed-text-v2-moe` on `localhost:11434`. Hosting that means paying for a box big enough to run Ollama alongside MySQL, Chroma and the app. Swapping to a hosted embedding API is usually cheaper and far simpler to operate. **Note: changing embedding model changes vector dimensions, so you must recreate both Chroma collections and re-embed everything.** Decide before you accumulate real user data. *(decision + ~1 day)*
- [ ] **Containerize:** Dockerfile for the app, compose for app + MySQL + Chroma with a persistent volume for Chroma. *(~2 days)*
- [ ] **Move secrets out of the repo.** `spring.datasource.password` is hardcoded in `application.properties` while your API keys correctly use `${ENV}` — bring the DB password in line, and confirm the file was never committed with the password in history before you push anywhere public. *(~0.5 day)*
- [ ] **Add Flyway.** `ddl-auto=update` will silently fail on anything it can't infer and gives you no rollback path once real user data exists. *(~1 day)*
- [ ] **Replace `System.out.println` with SLF4J** and stop logging user message content and raw stack traces — you're currently printing people's personal facts to stdout. Turn off `logging.level...advisor=DEBUG` in prod. *(~1 day)*
- [ ] **Backups** for MySQL and the Chroma volume. Memory loss is the worst possible failure for this product. *(~0.5 day)*
- [ ] **Health check + HTTPS + a domain.** Add `spring-boot-starter-actuator`. *(~0.5 day)*

---

## Phase 4 — Beta trust & polish

- [ ] **Write a short privacy note.** You're storing personal facts and uploaded PDFs, and forwarding them to Groq and Tavily. Even among friends, say plainly what's stored, where it goes, and how to delete it. *(~0.5 day)*
- [ ] **Delete-my-account and export-my-data.** Must purge MySQL rows *and* the corresponding Chroma vectors in both collections — easy to half-implement and leave orphaned vectors behind. *(~1 day)*
- [ ] **Graceful degradation.** Your `GlobalExceptionHandler` is already solid — surface those states in the UI (Groq down, Tavily down, Chroma unreachable) rather than showing a generic failure. *(~1 day)*
- [ ] **Tests.** Currently only the default context-load test. At minimum cover: memory upsert INSERT/UPDATE/IGNORE, per-user isolation on both memory and documents, and `RewriteDecisionService` heuristics. The isolation tests matter most — they're the ones protecting other people's data. *(~2-3 days)*
- [ ] **Onboarding.** A few example prompts on the empty state; nobody guesses "remember that I prefer X" unprompted. *(~1 day)*
- [ ] **A feedback channel** — even just a mailto link. *(~1 hour)*

---

## Aggressive cut: usable beta in ~3 weeks full-time

If you want testers in as fast as responsibly possible, do only this:

1. **All of Phase 0** — mandatory, and the duplicate-user bug alone would sink the beta *(~3 days)*
2. **Google OAuth + per-user document scoping + the session IDOR fix** *(~1 week)*
3. **Streaming endpoint + a deliberately minimal chat UI** — chat, session list, upload, memory list. No settings screens, no theming *(~1 week)*
4. **Docker compose on a single VPS, hosted embeddings, secrets in env, daily DB dump** *(~3 days)*
5. **A one-paragraph privacy note and a working delete-my-account** *(~1 day)*

Defer: Flyway, comprehensive tests, tool-activity indicators, analytics, rate limiting (with <20 known testers, watch your Groq dashboard manually instead).

---

## Suggested order

Phase 0 → Phase 1 → Phase 3 (deploy something end-to-end, even ugly) → Phase 2 → Phase 4.

Deploying before building the frontend is deliberate. The embedding-host decision and the auth flow both change what the frontend has to talk to, and discovering that after you've written a UI against `localhost` means reworking it.

---

## The two decisions to make before writing more code

1. **Hosted embeddings or self-hosted Ollama?** Changing later forces a full re-embed of every user's memories and documents.
2. **Spring AI's `ChatMemory` advisor, or your custom rewrite pipeline?** You currently have both, one of them non-functional. Keeping both doubles the surface area for context bugs and makes them hard to reason about.
