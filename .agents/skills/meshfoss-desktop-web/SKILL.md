---
name: meshfoss-desktop-web
description: >-
  Use this skill when modifying the MESHFOSS Desktop Electron wrapper or React 19
  Web/Renderer UI (src/, desktop/, server.ts, package.json). Covers TypeScript
  domain parity with Android core, Liquid Glass optics, Electron security
  settings, and local Node/Vite verification commands.
---

# MESHFOSS Desktop & Web Workflow

Follow this runbook when working on the Electron desktop shell (`desktop/`) or
React/Vite renderer (`src/`, `server.ts`, `index.html`).

## 1. Architecture & Parity

- `src/lib/` — pure TypeScript domain logic ported from Android (`meshCore.ts`,
  `liquidGlassMath.ts`, `homeworkCompletion.ts`, `i18n.ts`). Keep theme palettes,
  `NavTabKey` layout rules, and core calculations aligned with `app/src/main/java/ru/mesh/foss/core/`.
- `src/components/liquid/LiquidGlassSurface.tsx` — optical Liquid Glass container
  supporting all four design styles (`liquid`, `frosted`, `glass`, `plain`) and
  light/dark themes.
- `src/components/views/` & `src/components/modals/` — React 19 + Tailwind CSS v4
  + `motion/react` UI views.
- `desktop/main.cjs` & `desktop/preload.cjs` — Electron main process and IPC bridge.

## 2. Electron Security & Desktop Rules

- Keep `contextIsolation: true`, `nodeIntegration: false`, and `sandbox: true`
  in `desktop/main.cjs` `webPreferences`.
- Expose only minimal, explicit IPC channels through `contextBridge` in
  `desktop/preload.cjs` (`desktop:info`, `window:control`).
- Keep `setWindowOpenHandler` opening only `https://` / `http://` externally and
  returning `{ action: 'deny' }`.
- Preserve OS-specific window vibrancy (`vibrancy: 'under-window'` on macOS,
  `backgroundMaterial: 'acrylic'` on Windows).

## 3. Local Verification Steps

Unlike Android (which must only build in GitHub Actions), the Desktop/Web TypeScript
stack can and should be verified locally after edits:

1. Run TypeScript typecheck:
   ```bash
   npm run lint
   ```
2. Run Node unit tests (`tsx --test src/lib/*.test.ts`):
   ```bash
   npm test
   ```
3. Build the production Vite bundle:
   ```bash
   npm run build
   ```
4. If testing Electron bundling, prepare the renderer directory:
   ```bash
   npm run desktop:prepare
   ```
   (Remember `dist/`, `desktop/renderer/`, and `desktop/release/` are gitignored.)
