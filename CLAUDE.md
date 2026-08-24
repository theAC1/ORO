# ORO — Claude Code Notes

Privacy-first on-device voice transcription app for Android (Kotlin + Compose).
Flow: open app → speak → on-device transcription → auto-copy to clipboard.

## Hard product constraints (never violate)

- **Only permission: `RECORD_AUDIO`. Never add `INTERNET`.** The no-network
  guarantee is the core product promise; models ship in the APK or are
  imported via SAF (no permission).
- No keyboard/IME integration, no accessibility services, no background
  listening. Usage is a deliberate act.
- No analytics/telemetry/crash-reporting SaaS of any kind.
- Primary language German; UI strings live in `values/` (EN) + `values-de/`.

## Stack

- sherpa-onnx v1.13.6 prebuilt AAR in `app/libs/` (gitignored — `scripts/fetch-deps.*`)
- Bundled model: NVIDIA Canary-180m-flash int8 (`app/src/main/assets/models/canary/`,
  gitignored) + Silero VAD. Attribution CC-BY-4.0 required (README).
- AGP 8.7.3 · Gradle 8.11.1 · Kotlin 2.0.21 · minSdk 26 · target/compile 35 · JDK 17, no NDK.

## Building on this machine

Toolchain is portable, not on PATH:

```powershell
$env:JAVA_HOME="$env:LOCALAPPDATA\Android\jdk\jdk-17.0.20+8"
.\gradlew.bat assembleDebug
```

SDK: `%LOCALAPPDATA%\Android\Sdk` (via `local.properties`). Standalone Gradle:
`%LOCALAPPDATA%\Android\gradle\gradle-8.11.1\bin\gradle.bat`.

Release signing on this machine: keystore + password in
`%USERPROFILE%\.oro-signing\` (NEVER commit), wired via `oro.*` properties in
`%USERPROFILE%\.gradle\gradle.properties`. `assembleRelease` signs
automatically. Cert SHA-256 fingerprint is published in the README.

Remote: https://github.com/theAC1/ORO (public). Releases carry the signed APK.

## Key docs

- `docs/PRD.md` — product requirements
- `docs/ARCHITECTURE.md` — engine/model decision + pipeline (read before touching ASR code)
- `docs/research/` — cited model & OSS evaluations (2026-08)
