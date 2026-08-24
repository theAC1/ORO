# ORO — Architecture

**Status:** v1 decision · 2026-08-23 · basis: `docs/research/*.md`

## Decision summary

| Concern | Decision | Why |
|---|---|---|
| ASR engine | **sherpa-onnx v1.13.6** (Apache-2.0), prebuilt AAR vendored in `app/libs/` | Zero-NDK build (any contributor can build with stock Android SDK); one engine runs every relevant model family (NeMo Canary/Parakeet, Whisper ONNX, streaming Zipformer); built-in Silero VAD; Kotlin API with native Canary support (`OfflineCanaryModelConfig`). |
| Default model | **NVIDIA Canary-180m-flash int8** (CC-BY-4.0), ~198 MB, **bundled in APK assets** | Best German quality per MB found in research (WER ~5–6% ≈ Whisper-large class, vs 10–13% for the bigger whisper-small); native punctuation + capitalization; en/es/de/fr. Bundling ⇒ **no INTERNET permission** ⇒ provably offline. |
| VAD | **Silero VAD** via sherpa-onnx `Vad` (bundled `silero_vad.onnx`, ~2 MB) | Segments long dictation into utterances transcribed while you keep speaking (progressive results, bounded memory). Proven pattern (Transcribro, sherpa demos). |
| Permissions | **`RECORD_AUDIO` only.** No INTERNET, no foreground service in v1 | Core product promise. Screen is kept on during recording instead of using a mic foreground service (FGS would add two permissions; revisit for screen-off dictation in v1.1). |
| UI | Single-activity Jetpack Compose, Material 3, one screen | PRD N6: one screen does the job. |
| Language handling | Canary `srcLang`/`tgtLang` set explicitly; UI toggle DE/EN/FR/ES (default DE). Language switch recreates the recognizer (deterministic; `setConfig` exists but is less predictable) | Canary requires an explicit language; no auto-detect. |
| Transcript storage | In-memory only in v1 (clipboard is the product). Optional local history = v1.1 | Smallest privacy surface; PRD F6 deferred deliberately. |
| Max-quality option | v1.1: import bigger models (Parakeet-TDT-0.6b-v3 int8, Whisper turbo German) via SAF file picker — **no permission needed** | Keeps v1 lean and the no-INTERNET guarantee intact. |

## Deliberate deviation from research-agent recommendation

The OSS-research agent recommended whisper.cpp + Transcribro patterns (best F-Droid *main-repo* source-build purity). ORO chooses sherpa-onnx because the product's top priority is **German quality**, and the best German-per-MB models (NVIDIA NeMo family) only run on sherpa-onnx; Whisper-route parity would need a ~550 MB model. Trade-off accepted: the prebuilt AAR complicates F-Droid main-repo inclusion — distribution targets are GitHub Releases, Accrescent and IzzyOnDroid first. If F-Droid main repo becomes a hard requirement, the escape hatch is building sherpa-onnx from source in the F-Droid recipe (it is Apache-2.0 open source; only the *prebuilt* artifact is a convenience).

## Runtime pipeline

```
AudioRecord (16 kHz mono float, VOICE_RECOGNITION source)
  └─ 512-sample chunks ──► Silero VAD (sherpa-onnx Vad)
                             └─ closed speech segments ──► Channel (ordered)
                                                            └─ OfflineRecognizer (Canary int8, single-threaded consumer)
                                                                 └─ text segments appended to transcript state
Stop ──► vad.flush() ──► drain channel ──► final transcript ──► auto-copy to clipboard
```

- Segment cap ~18 s (`maxSpeechDuration`), silence close ~0.6 s: keeps each decode window well inside Canary's comfort zone and yields progressive feedback during long dictation.
- Recognizer decodes on a dedicated single-thread dispatcher (native object is not thread-safe); ONNX Runtime internally uses `numThreads = 2`.
- Ordering guarantee: one consumer coroutine processes segments FIFO, so transcript order always matches speech order.

## Module / file layout

```
app/src/main/java/app/oro/
  MainActivity.kt              activity, FLAG_SECURE, Compose host
  ui/OroApp.kt                 root composable, ViewModel factory wiring
  ui/RecordScreen.kt           mic button, transcript, actions, permission gate
  ui/theme/Theme.kt            Material 3 theme
  audio/Recorder.kt            capture seam (interface)
  audio/AudioRecorder.kt       AudioRecord loop → chunk callback
  asr/Language.kt              supported languages (de/en/fr/es)
  asr/SpeechToText.kt          recognizer seam (interface)
  asr/AsrEngine.kt             OfflineRecognizer wrapper (create/transcribe/release)
  asr/SpeechSegmenter.kt       VAD seam (interface)
  asr/VadSegmenter.kt          Vad wrapper (feed/flush → segments)
  transcript/TranscriptionDeps.kt         constructor seams + production wiring
  transcript/TranscriptionController.kt   ViewModel: state machine + pipeline
  transcript/ClipboardHelper.kt           clipboard sink (EXTRA_IS_SENSITIVE on 13+)
app/src/test/java/app/oro/transcript/    JVM state-machine tests (fakes via the seams)
app/src/main/assets/models/    canary/{encoder,decoder}.int8.onnx, tokens.txt, silero_vad.onnx
app/libs/sherpa-onnx-1.13.6.aar
```

## Concurrency contract (reviewed 2026-08-23)

- Native sherpa-onnx objects (`OfflineRecognizer`, `Vad`) are not thread-safe.
  All recognizer calls run on the single-threaded ASR dispatcher; VAD calls
  run on the recorder thread while recording and only after the recorder
  thread is joined during finalization.
- Finalization (user stop OR mic error) is entered through one atomic
  `compareAndSet(Recording → Finalizing)` gate, so the two paths can never
  finalize — or flush the VAD — concurrently.
- Engine swap on language change is create-then-swap: the old engine is
  released only after the new one exists, so a failed load can never leave a
  dangling handle for `retry()` to double-release.
- Teardown (`onCleared`) closes the segment channel, then releases natives in
  a task dispatched onto the same single ASR thread — strictly after any
  in-flight decode finishes.
- `loadEngine` flips state to `LoadingModel` synchronously on the caller's
  thread, closing the language-switch/start-recording TOCTOU window.
- Segment channel is UNLIMITED by deliberate choice: one queued segment is
  ≤ 1.1 MB (18 s × 16 kHz × 4 B) and dropping speech is worse than briefly
  buffering it; the consumer usually outruns the VAD.

## Security hardening (security review 2026-08-23)

- Clipboard writes set `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+) so
  OS/OEM clipboard sync (e.g. Phone Link) treats dictation as confidential.
- `FLAG_SECURE`: **removed 2026-08-24 by product decision** — Juan wants users
  to be able to screenshot their own transcripts; the blocked-screenshot UX
  outweighed the Recents-thumbnail exposure. Revisit as an opt-in "privacy
  screen" setting with the settings screen (#5).
- `scripts/fetch-deps.*` pin SHA-256 for the AAR and all model files.
- Release signing comes from `ORO_KEYSTORE_*` env vars / `oro.*` Gradle
  properties; the debug-key fallback exists for local testing only and must
  never be distributed (shared AOSP debug key ⇒ update-hijack risk).

## Build & toolchain

- AGP 8.7.3 · Gradle 8.11.1 · Kotlin 2.0.21 (+ compose plugin) · JDK 17 · compile/target SDK 35 · **minSdk 26**.
- `.onnx` assets marked `noCompress` (int8 barely compresses; faster load, mmap-friendly).
- ABIs: arm64-v8a, armeabi-v7a, x86_64 (x86_64 for emulator only; release builds may drop it).
- APK ≈ 230–260 MB (model dominates). Accepted: the price of "no network, ever".

## Licensing & attribution obligations

- sherpa-onnx: Apache-2.0 (NOTICE in README).
- Canary-180m-flash weights: **CC-BY-4.0 → attribution to NVIDIA required** in README + in-app about text.
- Silero VAD: MIT.
- ORO itself: MIT (compatible with all of the above).
