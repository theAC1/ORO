# ORO — Design Brief (for issue #10, v1.0 „das schöne Gewand")

> Hand this brief (plus a screenshot of the current app) to a design tool or
> designer. Do NOT hand over the whole repository — this file is the context
> that matters.

## What ORO is

A privacy-first dictation app for Android. One deliberate act: open → speak →
your words become text → the text is already in your clipboard. No accounts,
no cloud, no feed, no gamification. The app is used for 10–120 seconds at a
time, often many times a day, then immediately left.

**Brand essence:** ORO = gold (Spanish/Italian). Your spoken words are the
gold; the app is the quiet, precise tool that refines them. Current app icon:
gold microphone on near-black (#1C1B1F background, #E6C24C mic).

**The one differentiator to communicate visually:** nothing leaves the
device. The design should radiate calm, privacy, and craftsmanship — not
tech-bro AI glow. Think precision instrument, not chatbot.

## Hard constraints

- **Exactly one screen.** No navigation, no onboarding carousel, no tabs.
  (A small settings sheet/dialog may exist later.)
- Android, Jetpack Compose, Material 3 as the component base (dynamic color
  optional, brand palette preferred). Dark AND light theme required;
  dark-first is acceptable and fits the brand.
- Touch targets ≥ 48dp; the mic control is the hero and must be reachable
  one-handed (bottom half of the screen).
- German is the primary UI language (strings exist in DE + EN); leave room
  for longer German words.
- No imagery requiring network; no stock photos. Vector/shape-driven design.

## Screen anatomy (current, functional order works well)

1. Language selector: DE / EN / FR / ES (segmented control, top)
2. Transcript area: grows, editable after recording, placeholder text
   explains the privacy promise ("Deine Worte verlassen dieses Gerät nie.")
3. Action row: Copy · Share · Clear (only active when text exists)
4. Live level indicator while recording (currently a plain progress bar —
   free to reinvent: waveform, pulse, breathing ring…)
5. The mic button (hero): Ready → record; Recording → stop. Recording state
   must be unmistakable at a glance.
6. Status line: model loading / transcribing / error + retry

## States to design

- **Ready** (default, also first launch after a ~2–4s model load)
- **Loading model** (a few seconds; make waiting feel intentional)
- **Recording** (screen stays on; the moment of the product — make it feel
  alive, level-reactive, but never frantic)
- **Finalizing** ("Transkription läuft…", usually 1–3s)
- **Done** (text present, "copied" confirmation — currently a snackbar)
- **Error** (mic unavailable / model failed + retry)
- **Empty vs. filled transcript**

## Motion wishes (subtle, purposeful)

- Mic idle → recording: satisfying press + state morph (record → stop)
- Level-reactive animation while recording (driven by a 0..1 RMS value)
- Text segments appear progressively during dictation — a gentle way to
  show "it is already working" would be lovely
- "Copied to clipboard" moment deserves a small, quiet celebration

## Deliverables wanted

1. Visual direction (palette incl. dark/light, typography, the gold identity)
2. The one screen in all states listed above (mobile portrait, ~412×915dp)
3. Mic button component states + motion description
4. App icon refinement (keep: gold mic on dark, adaptive-icon safe zone)

## Anti-goals

- No multi-screen flows, no login, no paywall patterns, no confetti excess
- No "AI sparkle" clichés (✨ gradients everywhere)
- Nothing that implies cloud/chat (no bubbles, no send-arrow)
