---
name: meshfoss-ci-and-release
description: >-
  Use this skill when updating GitHub Actions workflows, preparing releases or
  tags, debugging CI/emulator failures, or auditing the repository before push in
  MESHFOSS. Enforces CI-only Android builds, release tag/nightly rules, and
  secrets/PII hygiene.
---

# MESHFOSS CI, Emulator & Release Workflow

Follow this runbook for `.github/workflows/`, `.github/scripts/`, release tagging,
and pre-push verification.

## 1. CI Workflows Overview

- [android.yml](../../../.github/workflows/android.yml) — runs `release-guard`,
  invokes `android-emulator.yml`, builds signed APK (`compileSdk 37.1`, JDK 17),
  and publishes releases. Triggered by `app/**`, `gradle/**`, `*.gradle.kts`,
  `gradle.properties`, `gradlew*`, and Android workflow/script paths.
- [android-emulator.yml](../../../.github/workflows/android-emulator.yml) —
  reusable Pixel 2 API 35 offline demo instrumentation run executing
  [test-phone.sh](../../../.github/scripts/test-phone.sh).
- [desktop.yml](../../../.github/workflows/desktop.yml) — runs `npm run lint`,
  `npm test`, `npm run build`, and packages Electron builds on Windows, Linux,
  and macOS. Triggered by `desktop/**`, `src/**`, `index.html`, `package*.json`,
  `server.ts`, `tsconfig.json`, `vite.config.ts`, and `desktop.yml`.
- [prerelease.yml](../../../.github/workflows/prerelease.yml) — non-main branch
  Android pre-release packaging.

## 2. Release & Branch Rules

- **Do not run Android SDK/NDK/Gradle locally.** Rely on GitHub Actions for APK
  compilation, JVM unit tests, and emulator instrumentation tests.
- **Stable release**: push a `v*` tag (e.g., `v3.1.0`) on `main` (not pre-release).
  `release-guard` ensures `nightly` / `desktop-nightly` does not publish in
  parallel when `HEAD` already has a `v*` tag.
- **Main push (untagged)**: publishes rolling `nightly` and `desktop-nightly`
  prereleases when matching path filters are touched.
- **Branches & PRs**: build and test without stable release publication (non-main
  branches only publish Android pre-releases if configured).
- Keep `package.json` `version` and `app/build.gradle.kts` `buildVersionName`
  fallback synchronized when bumping release versions.

## 3. Pre-Push Audit Checklist

1. Check working tree and ignored/sensitive files:
   ```bash
   git status
   ```
   Ensure `log.txt`, `refresh_mos.py`, `keystore.properties`, `.env`, cookie/token
   files, or PII (names, emails, phones, student IDs) are never staged or quoted.
2. If Android Java/Kotlin sources changed, run the `AGENTS.md` network audit:
   ```bash
   rg -n "HttpURLConnection|openConnection|Request\\.Builder|org\\.json" app/src/main/java
   ```
3. If `src/`, `desktop/`, or `server.ts` changed, run:
   ```bash
   npm run lint && npm test && npm run build
   ```
4. If workflow path filters or scripts changed, verify `paths:` in `android.yml`
   and `desktop.yml` still cover all relevant source files.
