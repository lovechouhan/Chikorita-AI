# Phase 0 — what changed, and the one step you must do by hand

Applied 2026-08-25. Five Phase 0 items are done. **Read the "Before you start the app" section first** — one of these fixes needs a manual database step or it will silently not take effect.

---

## ⚠ Before you start the app: dedupe the `user` table

The `email` column now has `unique = true, nullable = false`. With `ddl-auto=update`, Hibernate will try to add that index at startup — and **if the table already contains duplicate or NULL emails, the ALTER fails, Hibernate logs it as a WARN, and startup continues anyway**. The app boots with no constraint and you'd never notice.

The old `createUser()` guaranteed duplicates, so your table almost certainly has them.

### Recommended: start from a clean database

This is pre-beta with only your own test data, and it's the only option that leaves MySQL and Chroma consistent:

```sql
DROP DATABASE jarvi_db;
CREATE DATABASE jarvi_db;
```

Then delete the Chroma collections so no orphaned vectors survive:

```bash
curl -X DELETE http://localhost:8000/api/v2/tenants/default_tenant/databases/default_database/collections/jarvi_memory
curl -X DELETE http://localhost:8000/api/v2/tenants/default_tenant/databases/default_database/collections/jarvi_docs
```

Both are recreated automatically on next boot (`initialize-schema=true`).

### Alternative: keep your data and merge duplicates

Run `db/0001-dedupe-users.sql`. It repoints sessions and memories onto the lowest id per email, then deletes the leftovers.

**Important caveat:** memory vectors in Chroma carry `userId` in their metadata, and `MemoryRetrievalService` filters on that metadata. Repointing `user_id` in MySQL does **not** rewrite the Chroma metadata, so merged-away memories become unretrievable even though the MySQL rows look correct. If you care about those memories you'll need to re-embed them. That's why a clean start is the recommendation.

---

## Fixed

**1. Login no longer mints a new user every call** — `UserServices.loginOrRegister` replaces `createUser`. An existing email returns the existing row, so `userId` is stable and memories survive across logins. The id on the request body is deliberately ignored; until real auth exists, trusting it would let any caller claim another account. A concurrent-login race is caught (`DataIntegrityViolationException` → re-read) so the loser gets the real user instead of a 500. `createUser` was deleted rather than left in place, so nothing can call the old behaviour by accident.

**2. Prompt path casing** — `classpath:prompts/` → `classpath:Prompts/` in `ConversationRewriteService`. This one would only have shown up when you deployed to Linux or ran the packaged jar; on Windows it worked fine.

**3. One `ChatMessage` row per exchange** — was two, one of them a junk row with a null reply that then leaked into rewrite history. `saveUserMessage()` creates the row, `attachLLMResponse()` completes it. The row is committed before the Groq call, so a failed LLM call still preserves what the user typed.

Also reordered: the follow-up rewrite now runs **before** the user's turn is saved. Previously the current question was already in the table when the rewriter fetched history, so it appeared both as history and as "Current Question" in the same prompt.

**4. Session titles actually persist** — `setSessionTitle` had no `save()` and no `@Transactional`; it was working only because open-session-in-view happened to flush the dirty entity when a later repository call committed. The reorder in item 3 removed that later commit, which would have broken it — so it's now explicit.

**5. Upload limits** — 25MB per file, 100MB per request (the endpoint accepts multiple files). Spring's 1MB default rejected essentially every real PDF.

## Also fixed, found while reviewing the above

- **`GlobalExceptionHandler` now extends `ResponseEntityExceptionHandler`.** The catch-all `@ExceptionHandler(Exception.class)` was intercepting Spring's own 4xx exceptions and reporting them all as 500 — malformed JSON, missing `sessionId`, wrong HTTP method, unknown URL. Most importantly it would have turned an oversized upload into "Something went wrong", quietly undoing fix 5. Added an explicit 413 handler for `MaxUploadSizeExceededException` and a 400 for `IllegalArgumentException`.
- **Null-message guard in `AgentService.chat()`** — `ChatRequest` is a record, so `{}` as a body gave `message == null`, which inserted a null-content row and then threw an NPE in `setSessionTitle`. Now a 400.
- **`newChat` validates the user exists** — `getUserById` returns null on a miss, so a bad `userId` created a session with no owner, which then NPE'd on the next `/chat` call. Now a 400 up front, plus a guard in `chat()` for sessions already orphaned that way.
- **`getLastMessages(sessionId, limit)` honours `limit`** — the repository method was `findTop8By...`, so the argument was ignored. Replaced with a `Pageable` query, ordered by `createdAt DESC, id DESC` (the id tiebreaker matters because MySQL `DATETIME` from `ddl-auto=update` has second precision, so same-second turns had unstable ordering).
- **`UserServices.getUserChatSessions`** was looking up a *session* by `userId` and wrapping the result in `List.of()`, which throws on null. Repointed to the existing `findChatSessionByUserId`. It's currently uncalled, but it was a trap.

## Not verified by compiler

There's no JDK 17 or Maven in my sandbox, so **these changes have not been compiled**. They were checked by reading every call site against its target signature, and a second reviewer pass confirmed signatures, imports, Spring Data query validity and transaction boundaries. Still — build in IntelliJ before trusting it.

## Suggested smoke test

1. `POST /user/login` with `{"name":"Victus","email":"you@example.com"}` → note the id
2. `POST /user/login` again with the same email → **must return the same id** (this is the bug that mattered)
3. `GET /chat/newChat?userId={id}` → note the sessionId
4. `POST /chat?sessionId={id}` with `{"message":"remember that my favourite actor is Salman Khan"}`
5. Ask "who is my favourite actor?" → should hit `SearchMemoryTool`
6. Check `chat_message`: **one row per exchange**, no null-reply rows
7. Check `chat_session`: `title` is populated
8. `POST /chat` with body `{}` → 400, not 500
9. Upload a PDF over 25MB → 413 with a readable message, not 500

## Phase 0 completion — 2026-09-27

The remaining four Phase 0 items are now complete:

- Session/message APIs return DTOs rather than JPA entities; this removes the JSON recursion and lazy-loading failure risk.
- A new MySQL `stored_document` table tracks each uploaded source and its chunk count. Source listings, statistics and duplicate checks now query that index instead of using vector similarity as an accidental list-all operation.
- `clearDocs()` deletes vectors source-by-source, then clears the document index.
- Session lookup and deletion endpoints are implemented as `GET` / `DELETE /sessions/{sessionId}?userId=…`. Deletion also clears the session's Spring AI `ChatMemory` rows.

**One-time migration note:** documents uploaded before this change exist only in Chroma, so they are not present in `stored_document`. Clear and re-upload those PDFs once; after that, the index and vector collection stay aligned.

---

# Round 2 — chat memory turned on (2026-08-26)

The `ChatMemory` bean existed and `AgentService` was setting `CONVERSATION_ID`, but no advisor consumed it, so **the model was receiving zero conversation history**. The system prompt's "Use conversation history to understand follow-up questions" was not true. Only the hand-rolled `ConversationRewriteService` was carrying context.

**Why it wasn't just "register the advisor":** the single `groqAI` client is injected into six places — `AgentService`, `ConversationRewriteService`, `MemoryClassificationService`, `MemoryDecisionService`, `DocumentService`, and two controllers. None of the utility callers set a `CONVERSATION_ID`, so a default-registered advisor would have written every rewrite and classification prompt into the one shared `"default"` conversation and replayed that back on later calls.

**What changed:**

- `GroqConfigurations` now exposes two beans. `groqAgent` has `MessageChatMemoryAdvisor` and is used only by `AgentService`. `groqAI` stays stateless for one-shot utility calls. Also removed a stray unused field and import.
- `AgentService` injects `@Qualifier("groqAgent")`.
- The rewrite hop is gated behind `jarvi.chat.rewrite-enabled`, **default false**. Real history makes it redundant, and it costs an extra LLM round-trip per turn. Kept as a flag rather than deleted so you can A/B it, since I can't test against your Groq key.
- `ChatMemoryConfig` window is now `jarvi.chat.memory.max-messages`, default 20 (was hardcoded 10). Counts messages, not turns.
- Fixed the `"I service unavailable"` typo in `AiServiceException`.

**Reviewed, not compiled.** A second pass confirmed all three `ChatClient` beans resolve (every one of the seven injection sites carries an explicit `@Qualifier`), the system prompt is not duplicated into the store, and tool-call messages are never persisted — so there's no orphaned-`tool`-role 400 risk from window truncation.

## Follow-up review status

1. **Resolved 2026-09-27:** the unused `geminiAIchatclient` bean was removed. It had no injection points and could have written internal prompts to the shared default conversation.
2. **Failed LLM calls leave an orphan `USER` message in the memory window.** The advisor stores the user message before the model call; the assistant reply is only stored on success. Repeated failures accumulate consecutive user messages that get replayed every turn — wasted tokens and a re-asked question. Groq accepts it, so it's not an error, just waste.
3. **Resolved 2026-09-27:** deleting a session now calls `ChatMemory.clear(sessionId)` before deleting its database record.
4. **Resolved 2026-09-27:** the inert misspelled `@Qualifier("graqAI")` field annotation was removed when `DocumentService` was converted to explicit constructor injection.

Plus three cosmetic ones: `import lombok.*` unused in `AgentService`, three inert field-level `@Qualifier`s on `final` fields, and dead `ChatClient` fields in `DocumentController` / `DocumentService` / `ChatController`.

**Also worth knowing:** raising `max-messages` costs more than tokens. `MessageWindowChatMemory.add` is a full `DELETE` + batch re-`INSERT` of the window, and the advisor calls it twice per turn — so at 20 messages that's roughly 80 row writes per chat turn.

## Extra smoke test for this round

1. Ask "who is Salman Khan?" then "how old is he?" with `jarvi.chat.rewrite-enabled=false` → the second answer should resolve "he" correctly. This is the thing that previously only worked via the regex rewriter.
2. Then try "say that in one line" → should work now, and would **not** have worked before (no keyword match in `RewriteDecisionService`).
3. Check the `SPRING_AI_CHAT_MEMORY` table: rows should carry `conversation_id` = your sessionId, and only `USER` / `ASSISTANT` types.
4. Start a second session and confirm its history is separate.
