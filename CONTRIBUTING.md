# Contributing to Abimux AI (`TermuxAI`)

Thank you for your interest in contributing to **Abimux AI** (`marothiaabhi/TermuxAI`)! Everyone is welcome to view the code, open issues, comment, and propose edits or cleanups through **Pull Requests**.

> All changes to `main` are reviewed and approved by the repository maintainer before merging.

## How to Propose Changes

1. **Fork** this repository to your GitHub account.
2. **Create a branch** from `main`:
   ```bash
   git checkout -b feat/your-change-name
   ```
3. **Make focused changes** and keep upstream Termux licensing/attribution intact (`LICENSE.md`).
4. **Run unit tests and build locally**:
   ```bash
   gradle :app:downloadBootstraps
   TERMUX_APK_VERSION_TAG=ai-dev gradle :app:assembleDebug :app:testDebugUnitTest --tests "com.termux.app.ai.TermuxAiEngineTest"
   ```
5. **Never commit secrets**: do not include Gemini/OpenAI/Groq/OpenRouter API keys, `local.properties`, or personal production keystores.
6. **Commit and push** to your fork, then open a **Pull Request** against `main` using the PR template.

## Upstream Attribution

Abimux AI is built on top of [termux/termux-app](https://github.com/termux/termux-app) (GPL-3.0). Issues specifically about **Termux packages** belong in [termux/termux-packages](https://github.com/termux/termux-packages), while issues about the **Abimux AI HUD, Voice AI, or one-tap kits** belong in this repository.
