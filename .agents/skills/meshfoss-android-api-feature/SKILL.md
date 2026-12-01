---
name: meshfoss-android-api-feature
description: >-
  Use this skill when adding or modifying Android REST endpoints, Gson DTOs,
  MeshClient calls, pure domain logic, or feature screens in MESHFOSS. Covers
  Retrofit + Gson compliance, MESH gateway header quirks, CDZ read-only rules,
  Sensitive log scrubbing, R8 keep rules, and pre-PR checks.
---

# MESHFOSS Android API & Feature Workflow

Follow this runbook when implementing or updating Android networking, domain
logic, or Compose screens in `app/`. Always respect [AGENTS.md](../../../AGENTS.md)
and [ARCHITECTURE.md](../../../docs/ARCHITECTURE.md).

## 1. Place code in the right layer

- `app/src/main/java/ru/mesh/foss/core/` — pure Kotlin logic, parsing, filters,
  and formatting with zero Android framework imports (must run in JVM unit tests).
- `app/src/main/java/ru/mesh/foss/data/api/` — Retrofit interfaces (`MeshApiService`,
  `DiaryApiService`, `SchoolApiService`, etc.).
- `app/src/main/java/ru/mesh/foss/data/model/` — Gson `data class` DTOs.
- `app/src/main/java/ru/mesh/foss/data/` — `MeshClient`, `SessionStore`, repositories.
- `app/src/main/java/ru/mesh/foss/ui/` — shared Compose components, `AppTheme`,
  Liquid Glass surfaces (`LiquidGlass`, `Glass`).
- `app/src/main/java/ru/mesh/foss/feature/<name>/` — screen-specific UI & state.
  Never import one `feature/*` package from another; move shared pieces to `ui/` or `core/`.

## 2. Add or update a Retrofit + Gson endpoint

1. **Define DTOs** in `data/model/<Feature>Models.kt`:
   - Use Kotlin `data class` with `@SerializedName("...")` on every field.
   - Provide safe defaults / nullable types so partial server responses do not crash.
   - If DTOs are placed outside `ru.mesh.foss.data.model.**`, add `-keep` rules in
     [app/proguard-rules.pro](../../../app/proguard-rules.pro).
2. **Add Retrofit method** in `data/api/MeshApiService.kt` or a sub-interface it extends:
   - Pass explicit `@HeaderMap headers: Map<String, String>` (do not add global auth interceptors).
   - Return `Call<MyDto>` (or `RequestBody` with explicit `Content-Type` for non-JSON payloads).
   - Never use `HttpURLConnection`, `URL.openConnection()`, manual `OkHttpClient.newCall(Request.Builder())`
     for JSON/REST, `org.json.JSONObject` for new network models, or hidden WebViews.
3. **Wire `MeshClient` headers & auth** in [MeshClient.kt](../../../app/src/main/java/ru/mesh/foss/data/MeshClient.kt):
   - Standard familyweb calls: `MeshCore.baseHeaders()` + `MeshCore.authHeaders()`.
   - `pass/entrances/*` calls: use `includeAuthToken = false` (Bearer only; sending both
     `Authorization` and `Auth-Token` causes `401`).
   - `food/meals/*` calls: use cookie `aupd_token=<token>` without `Authorization`.
   - CDZ endpoints: **read-only only** (`GET`/`POST` to read); never call
     `start-attempt`, answer submission, or `complete_attempt`.
4. **Scrub logs & protect multi-account isolation**:
   - Pass every new log message through `Sensitive.scrub(...)`. Never log tokens,
     cookies, names, emails, phones, student IDs, or attempt payloads.
   - Keep tokens, cookies, and caches scoped per account in `SessionStore` / `AccountRegistry`.

## 3. Keep UI & Compose compliant

- Maintain Material 3 Expressive & `Design.PLAIN` / `Design.LIQUID` parity.
- Never scale navigation/action icons on press or drag.
- Never display raw JSON, UUIDs, or literal `"null"` strings in the UI.
- Update [docs/api/openapi.yaml](../../../docs/api/openapi.yaml) and
  [docs/API.md](../../../docs/API.md) if the API contract changes.

## 4. Verification (No Local Gradle!)

Per `AGENTS.md`, **do not run Android SDK, NDK, or Gradle locally** — CI handles
compilation and tests on GitHub Actions. Always run these local checks before finishing:

1. Add or update JVM tests in `app/src/test/java/ru/mesh/foss/`.
2. Run the mandatory networking audit:
   ```bash
   rg -n "HttpURLConnection|openConnection|Request\\.Builder|org\\.json" app/src/main/java
   ```
   Verify zero unapproved new matches exist.
3. Confirm `git status` is clean of secrets (`log.txt`, `refresh_mos.py`,
   `keystore.properties`, token/cookie dumps).
