# Research: Existing OSS Apps & Engines for On-Device Whisper-Style Dictation

**Date:** 2026-08-23 · **Method:** GitHub API, Maven Central/JitPack API, F-Droid pages, background research agent. Unverified items marked UNVERIFIED.

## Existing apps

| App | Engine | Models | License | Permissions | Status |
|---|---|---|---|---|---|
| **Transcribro** (soupslurpr) | whisper.cpp (vendored official Android JNI lib) + Silero VAD via onnxruntime-android | Bundled tiny.en q8 in assets (English-only) | ISC (permissive) | **RECORD_AUDIO only — no INTERNET** | Active (2025-08), 735★, Accrescent + GitHub releases, not on F-Droid |
| FUTO Voice Input | Whisper | Downloads | **Source First 1.0 — NOT open source, code not reusable** | n/a | Superseded by FUTO Keyboard |
| whisperIME (woheller69) | Whisper TFLite | Downloads ~435MB on first launch (→ INTERNET, F-Droid anti-feature flag) | MIT | INTERNET, RECORD_AUDIO, FGS, notifications, BT, … | Very active, on F-Droid |
| Sayboard | Vosk | Downloads | GPL-3.0 | IME | Active |

No maintained single-purpose "dictate → clipboard" minimal app exists. Transcribro is the closest production-validated pattern (bundled model, RECORD_AUDIO-only, Compose/M3, VAD-segmented dictation); whisperIME's standalone mode confirms clipboard-copy flow.

## Engines

| Engine | Integration | Build | License | Notes |
|---|---|---|---|---|
| **sherpa-onnx v1.13.6** | Prebuilt AAR (GitHub releases: `sherpa-onnx-1.13.6.aar`) or JitPack `com.github.k2-fsa:sherpa-onnx:v1.13.6`. **NOT on Maven Central** (verified). | **Zero NDK.** 4 ABIs. | Apache-2.0 | Kotlin API (`OfflineRecognizer`), built-in Silero VAD (`Vad.kt`), demo apps `SherpaOnnxVadAsr`, `SherpaOnnxSimulateStreamingAsr`. Runs Whisper ONNX, NeMo Canary/Parakeet, streaming Zipformer. Very active (2026-08). |
| **whisper.cpp `examples/whisper.android`** | Vendor repo as submodule, lift `lib` module (`com.whispercpp`, Kotlin coroutine API + JNI + CMake) | **NDK + CMake required** | MIT | Built-in Silero VAD since 2025 (#3003). Batch only; no streaming models. Transcribro validated this in production. |
| whisper-jni (givimad) | — | — | Apache-2.0 | Desktop JVM only, **no Android**. Ruled out. |
| usefulsensors Whisper TFLite | — | — | MIT | **Archived 2023.** Ruled out. |
| Raw onnxruntime-android | — | — | MIT | Reinvents sherpa-onnx. Ruled out. |
| android-vad (gkonovalov) | JitPack `com.github.gkonovalov.android-vad:silero:2.0.10` | AAR | MIT | Standalone VAD alternative. |

## Key technical facts

- **Streaming vs batch:** proven Android pattern is **VAD-segmented record-then-transcribe** (Transcribro, whisperIME, sherpa-onnx demos). whisper.cpp sliding-window streaming is battery-hostile on mobile. True streaming partials exist only via sherpa-onnx streaming models (Zipformer; German only via Kroko-ASR, CC-BY-SA/commercial).
- **Audio:** 16 kHz mono PCM via `AudioRecord`.
- **Foreground service:** only needed for screen-off/long-recording. API 34+ requires `foregroundServiceType="microphone"` + `FOREGROUND_SERVICE_MICROPHONE`, must start while app in foreground. A pure foreground flow needs **no FGS and no extra permissions**.
- **F-Droid:** no positive "offline" badge exists — the win is *absence* of anti-feature warnings + a RECORD_AUDIO-only permission list. Runtime model downloads from HF get flagged (NonFreeNet, see whisperIME). Bundling the model avoids INTERNET permission and the flag. Prebuilt AAR (binary blob) complicates F-Droid *main-repo* inclusion (analysis, UNVERIFIED as formal policy); IzzyOnDroid + GitHub Releases + Accrescent unaffected.

## Recommendation (as delivered by research agent)

Primary suggestion was whisper.cpp + Transcribro patterns (best F-Droid source-build purity); sherpa-onnx flagged as the best zero-NDK option and the escape hatch for non-Whisper models.

**ORO decision deviates deliberately — see `docs/ARCHITECTURE.md`:** German quality is the top product priority, and the best German models (NVIDIA Canary-180m-flash, Parakeet) only run on sherpa-onnx. Combined with zero-NDK builds, one engine covering all model families, and built-in VAD, sherpa-onnx wins for ORO despite the F-Droid main-repo nuance.

## Sources
github.com/soupslurpr/Transcribro · github.com/ggml-org/whisper.cpp (examples/whisper.android, issue #3003) · github.com/k2-fsa/sherpa-onnx (jitpack.yml, android/, kotlin-api/, release v1.13.6) · github.com/woheller69/whisperIME + f-droid.org/en/packages/org.woheller69.whisper · github.com/futo-org/voice-input + FTL license · github.com/GiviMAD/whisper-jni · github.com/moonshine-ai/openai-whisper (archived) · github.com/ElishaAz/Sayboard · github.com/gkonovalov/android-vad · f-droid.org/docs/Anti-Features · developer.android.com FGS docs
