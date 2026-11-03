# Chikorita AI frontend API contract

Source of truth: the current Spring Boot controllers and DTOs in `src/main/java/com/memex/jarvi`. This document records only behavior implemented by the backend as inspected on 2026-10-13.

## Base URL and authentication

- Development server: `http://localhost:8080` (`server.port=8080`).
- There is no API version prefix.
- All routes except `/auth/signup` and `/auth/login` require `Authorization: Bearer <token>`.
- `POST /auth/login` returns `{ "token": "<JWT>", "type": "Bearer" }` with HTTP 200.
- Tokens are signed JWTs with the email as their subject and a configured 24-hour lifetime (`jwt.expiration=86400000`). The server does not expose a refresh or logout endpoint.
- A missing/invalid token is not converted to a structured JSON error by the backend. Protected routes will be rejected by Spring Security. The frontend must treat both 401 and 403 as an expired/invalid session.

## Authentication

| Operation | Request | Successful response | Known error behavior |
| --- | --- | --- | --- |
| Sign up | `POST /auth/signup`, JSON `{ "name": string, "email": string, "password": string }` | `201`, text: `User registered successfully` | `409`, text: `Email already registered` |
| Log in | `POST /auth/login`, JSON `{ "email": string, "password": string }` | `200`, JSON `{ token: string, type: "Bearer" }` | Invalid credentials are not explicitly mapped by the controller; do not depend on a JSON error shape. |

No request validation annotations are present. The frontend should validate required fields for a better user experience, but backend responses remain authoritative.

## Chat

| Operation | Request | Successful response |
| --- | --- | --- |
| Create session | `GET /chat/newChat` | `200`, text: `New Session created with sessionId :- <id>` |
| Send a turn | `POST /chat?sessionId=<number>`, JSON `{ "message": string }` | `200`, plain-text assistant reply |
| List sessions | `GET /sessions/getAllSessions` | `200`, `ChatSessionResponse[]` |
| Get a session | `GET /sessions/{sessionId}` | `200`, `ChatSessionResponse` |
| Get session messages | `GET /sessions/{sessionId}/messages` | `200`, `ChatMessageResponse[]` |
| Delete session | `DELETE /sessions/{sessionId}` | `204`, empty body |

```ts
interface ChatSessionResponse {
  id: number;
  title: string | null;
  createdAt: string; // Spring LocalDateTime serialization
  updatedAt: string;
}

interface ChatMessageResponse {
  id: number;
  userContent: string | null;
  assistantContent: string | null;
  createdAt: string;
}
```

Important integration notes:

- Chat is request/response, not streaming.
- `message` must be non-blank; a blank/missing value results in `400` text: `Message cannot be empty.`
- The backend stores one row per user/assistant exchange. If the AI call fails, a row can have `assistantContent: null`; the UI must render that safely.
- Sessions are returned newest-updated first. Message query ordering is not specified in its repository query, so the frontend should sort by `createdAt`, then `id`.
- Creation returns text rather than a typed session object. The client can refresh the list and select the newest session, but this is not a concurrency-safe session-ID contract. A future backend response of `ChatSessionResponse` would be needed for a fully reliable create-and-open flow.
- `ChatMessageController` exists but has no endpoints.

## Documents

| Operation | Request | Successful response | Error mapping |
| --- | --- | --- | --- |
| Upload PDFs | `POST /upload-pdf`, `multipart/form-data`, repeat the field name `file` for each PDF | `200`, text: `<uploaded> uploaded, <skipped> skipped.` | duplicate: `409`; processing errors: `400`; request size limits: 25 MB per file, 100 MB total |
| List sources | `GET /sources` | `200`, `string[]` filenames | — |
| Delete source | `DELETE /documents?fileName=<encoded filename>` | `200`, text: `<fileName> deleted successfully.` | missing file: `404`; deletion failure: `500` |
| Clear all sources | `GET /clear-docs` | `200`, text: `All your documents cleared successfully.` | — |
| Statistics | `GET /stats` | `200`, JSON `{ "files": number, "chunks": number }` | — |

Notes:

- The server processes PDFs and will reject duplicate filenames per user. It does not return individual document metadata.
- The upload controller accepts an array of multipart files under the exact field name `file`; a single file is supported by sending one field with that name.
- `GET /clear-docs` is destructive despite using GET. The UI must require confirmation and only show success after the request resolves.
- The browser cannot establish the success of an upload/delete beyond the returned HTTP response; refresh the source list and stats after successful mutations.

## Server folder watcher

| Operation | Request | Successful response |
| --- | --- | --- |
| Set and start watcher | `POST /folder/path`, JSON `{ "folderPath": string }` | `200`, text: `Folder path saved successfully` |

Validation errors are `400` text for an empty, missing, nonexistent, or non-directory path. If the authenticated database user is absent, the endpoint returns `404` text: `User not found`.

The watcher runs **on the Spring Boot server machine**. It persists the supplied path and restarts when that server restarts. It watches only newly created files in the selected directory (not subdirectories, existing files, edits, or deletions), ignores non-PDF files, waits until a PDF size is stable, and indexes it. There is no endpoint to read watcher status, stop it, or select a local client folder. A cloud-hosted backend cannot watch a user’s computer through this API.

## Memory and search

The backend includes internal AI tools to search, store, list, and delete user memories, plus document and web search tools. These tools are invoked by the chat agent. There are **no public memory-management REST endpoints**, no memory list screen API, and no direct document-search endpoint. The frontend must not claim those features are independently available.

## Errors

Business errors are generally plain-text response bodies, not JSON. Explicit mappings are:

- `400`: document processing failures and `IllegalArgumentException` messages.
- `404`: missing document (and explicit missing user in folder setup).
- `409`: duplicate document or duplicate signup email.
- `503`: unavailable AI service or web search service.
- `500`: document deletion failures and all uncaught exceptions, with text `Something went wrong. Please try again.`

Spring MVC/HTTP errors such as malformed JSON, missing parameters, unsupported methods, and unknown routes retain their native 4xx status. The frontend error adapter should read text responses first and use a safe fallback message.

## CORS and deployment requirement

No `@CrossOrigin`, `CorsConfigurationSource`, MVC CORS configuration, or `.cors()` security configuration exists. Therefore a Vite app served from `http://localhost:5173` cannot call the backend directly in a browser without a CORS failure.

For development, the frontend can use a Vite proxy from `/api` to `http://localhost:8080`; this avoids browser cross-origin calls without changing the backend. For production, serve the frontend through the same origin/reverse proxy as Spring Boot, or request a backend CORS change. A standalone frontend hosted on a different origin is not currently supported by the backend.

## Endpoints not available

- No current-user/profile endpoint.
- No token refresh, logout, or token-validation endpoint.
- No typed create-chat response.
- No memory CRUD API.
- No folder watcher status, list, or stop endpoint.
- No document metadata endpoint beyond filenames and aggregate stats.
- No direct semantic-search endpoint.
