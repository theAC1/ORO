# Handoff: ORO — Der eine Screen (v1.0 „das schöne Gewand")

## Overview
Redesign des einzigen Screens der ORO Diktier-App (Android, Jetpack Compose, Material 3 als Basis). Privacy-first: open → speak → Text ist in der Zwischenablage. Ruhig, präzise, handwerklich — Präzisionsinstrument, kein Chatbot.

## About the Design Files
Die Dateien in diesem Paket sind **Design-Referenzen in HTML** (interaktiver Prototyp), kein Produktionscode. Aufgabe: dieses Design in der bestehenden Compose/Material-3-Codebasis **nachbauen** — mit den etablierten Patterns des Repos (Theme, Strings-Ressourcen DE/EN, State-Handling). `ORO Prototyp.dc.html` im Browser öffnen: Mic tippen simuliert den kompletten Flow; Chips unter dem Gerät schalten alle Zustände durch.

## Fidelity
**High-fidelity.** Farben, Typo, Abstände, Radii und Motion-Werte sind final gemeint und unten exakt spezifiziert. Pixel-Maße sind dp 1:1 (Prototyp: 412×892).

## Screen-Aufbau (ein Screen, vertikal)
Horizontales Padding 22dp, Hintergrund `bg`.

1. **Topbar** (Höhe 26dp, 12dp unter Statusbar): links Wortmarke „ORO" (Mono 13sp, letter-spacing 0.32em, Farbe `goldTx`, Medium). Rechts Badge „100 % lokal": Pill, 1dp Border `hair`, Padding 4×10dp, 5dp-Punkt `goldLine` + Mono 10sp `dim`.
2. **Sprachwahl** (Segmented, 14dp Abstand): Höhe 42dp, Radius 21dp, Fläche `sur`. 4 gleiche Segmente DE/EN/FR/ES, Mono 12sp, letter-spacing 0.1em. Indikator: Gold-Pill (`gold`), inset 3dp, Radius 18dp, gleitet per Slide-Animation 280ms cubic-bezier(.3,.8,.3,1). Aktives Label: Farbe `ink`, SemiBold; inaktiv `dim`, Medium. Während Aufnahme/Finalisierung deaktiviert (keine Interaktion).
3. **Transkript-Karte** (füllt Resthöhe, 16dp Abstand): Fläche `sur`, Radius 26dp, 1dp Border `hair`, Padding 22/24/30dp. Text: **Serif** 20sp, line-height 1.62, Farbe `tx`, editierbar nach Aufnahme.
   - **Leer (Placeholder):** Serif 22sp, 1.5, `dim`: „Deine Worte verlassen dieses Gerät nie." — „nie." mit 2dp Unterstreichung `goldSoft`. Darunter Mono 9.5sp, letter-spacing 0.24em, `faint`: „OFFLINE · KEIN KONTO · KEINE CLOUD".
   - **Gefüllt:** unten rechts Wortzähler, Mono 10sp `faint` („12 Wörter").
   - **Während Aufnahme:** Kartenborder wird `goldSoft` (Transition 400ms).
4. **Aktionsreihe** (3 gleiche Spalten, gap 8dp, 14dp Abstand): Buttons 46dp hoch, Radius 14dp, 1dp Border `hair`, transparent. Icon 15dp (`goldTx`; Leeren-Icon `dim`) + Label 13sp Medium `tx`: „Kopieren / Teilen / Leeren". Nur aktiv wenn Text vorhanden (sonst Opacity 0.35, nicht klickbar; Übergang 350ms). Hover/Pressed: Fläche `sur`, Scale 0.97.
5. **Ticks-Pegelmeter** (Höhe 30dp, zentriert, 14dp Abstand): 29 Ticks, je 2×3dp, Radius 1dp, gap 5dp, Farbe `tickIdle`. Bei Aufnahme: Farbe `goldLine`, Höhen 3–26dp RMS-getrieben (Formel unter Motion).
6. **Mic-Button (Hero)** (Zone 118dp, zentriert): Kreis 92dp, Fläche `gold`, Shadow 0/12/30 rgba(230,194,76,.22). Mic-Glyphe 32dp in `ink`. Dahinter 2 Halo-Ringe (92dp, 1.5dp bzw. 1dp Border `goldLine`), nur bei Aufnahme sichtbar. Touch-Target ≥ 92dp, einhändig erreichbar (untere Bildschirmhälfte).
7. **Statuszeile** (20dp, zentriert, 18dp Bottom-Abstand): 5dp-Punkt + Mono 11.5sp. Texte/Farben je Zustand siehe unten. Bei Fehler zusätzlich „Erneut versuchen" (Mono 11.5sp `goldTx`, gepunktete Unterstreichung).
8. **Kopiert-Pill (Toast)**: schwebt zentriert ~256dp über Unterkante (über dem Pegelmeter, verdeckt nie die Aktionsreihe). Fläche `sur2`, 1dp Border `hair`, Radius 999, Padding 10×16dp, Shadow 0/10/28 rgba(0,0,0,.3). Gold-Check 15dp + Text 12.5sp Medium `tx`. Auto-Hide nach 2.2s.

## Zustände (State Machine)
`loading → ready ⇄ recording → finalizing → done`, `error` aus loading/recording.

- **loading** (~2–4s Modell-Load): Mic-Button als Outline-Kreis (2dp `hair`) mit rotierendem Gold-Bogen (border-top `goldLine`, 1.1s linear, endlos), Glyphe `faint`. Status: „Modell wird geladen …" (`goldTx`, Punkt pulsiert). Placeholder sichtbar.
- **ready**: Gold-Button mit Mic-Glyphe, atmet (Scale 1↔1.014, 4.6s ease-in-out). Status: „Bereit · Alles bleibt auf diesem Gerät" (`dim`).
- **recording**: Glyphe morpht zu Stop-Quadrat (26dp, Radius 8dp, `ink`). Halos + Ticks folgen RMS. Segmente erscheinen progressiv, Gold-Caret (3×20dp, Blink 1.1s) am Textende. Status: „Aufnahme · 0:07" (Timer, `goldTx`). Screen bleibt an.
- **finalizing** (1–3s): Caret bleibt, Status „Transkription läuft …" (`goldTx`, Punkt pulsiert).
- **done**: voller Text, Aktionen aktiv, Auto-Copy in Zwischenablage + Pill „Automatisch kopiert" (nach ~380ms). Status: „Fertig · Text in der Zwischenablage" (`dim`, Punkt gold).
- **error**: Status „Mikrofon nicht verfügbar." (`err`) + Retry-Link → zurück zu loading.

## Interactions & Motion (exakte Werte)
- **Mic ⇄ Stop Morph**: Crossfade + Scale (0.5→1), 220ms, beidseitig. Pressed: Button Scale 0.93, 160ms cubic-bezier(.3,.8,.4,1).
- **RMS-Mapping** (Eingang: geglätteter Pegel r ∈ 0..1; Glättung: `r += (target − r) · 0.22` pro Frame; zweiter, trägerer Wert r2 mit Faktor 0.07):
  - Halo A: `scale = 1 + r·0.42`, `opacity = 0.10 + r·0.38`
  - Halo B: `scale = 1.10 + r2·0.85`, `opacity = 0.05 + r2·0.22`
  - Button-Glow: `shadow-blur = 30 + r·26`, `alpha = 0.22 + r·0.30`
  - Tick i (Mitte c=14): `falloff = 0.35 + 0.65·cos(min(1,|i−c|/c)·π/2)`; `shimmer = 0.3 + 0.7·(0.5+0.5·sin(t·5.4 + i·0.9))^1.6`; `height = 3 + 23·min(1, r·shimmer·falloff·1.5)` dp. Lebendig, nie hektisch.
- **Textsegmente**: Fade-in + 7dp Rise, 340ms cubic-bezier(.22,.8,.3,1), pro Segment (alle ~0.8–1.4s).
- **Kopiert-Pill**: Slide-up + Fade 300ms cubic-bezier(.2,.9,.3,1.15) mit leichtem Overshoot; Check zeichnet sich per Stroke 450ms.
- **Sprachwechsel-Indikator**: 280ms cubic-bezier(.3,.8,.3,1).
- **Theme-Wechsel**: Flächen/Farben 350ms.
- **Reduced Motion** (System-Einstellung respektieren): Atmen aus, Caret statisch (Opacity min 0.85), Halos statisch (0.22/0.10 bei Aufnahme), Ticks ohne Shimmer (uniform, folgen nur r), Punkt-Puls aus.

## State Management (Compose)
- `phase: Loading|Ready|Recording|Finalizing|Done|Error`
- `lang: DE|EN|FR|ES` (Sprachwahl gesperrt während Recording/Finalizing)
- `segments: List<String>` (progressiv), `elapsedSec: Int`, `rms: Float` (0..1, vom Recorder), `toast: String?` (Auto-Dismiss 2.2s)
- Trigger: Mic-Tap (Ready/Done→Recording, Recording→Finalizing), Modell-Load abgeschlossen (Loading→Ready), Transkript fertig (→Done + Auto-Copy), Fehler (→Error), Retry (→Loading), Leeren (→Ready, leer).

## Design Tokens
**Dunkel (Standard)** / **Hell**:
- `bg` #1C1B1F / #F6F2E8 · `sur` #232228 / #FDFBF4 · `sur2` #2B2A31 / #FFFFFF
- `tx` #EDE8DB / #1F1D18 · `dim` 55 % von tx / 58 % · `faint` 32 % / 36 %
- `hair` rgba(235,226,200,.10) / rgba(28,27,31,.12)
- `gold` (Button-Fläche) #E6C24C / #E6C24C · `goldTx` (Text/Icons) #E6C24C / #8F7215 · `goldLine` (Ringe/Ticks/Caret) #E6C24C / #C09A26 · `goldSoft` rgba(230,194,76,.35) / rgba(178,141,32,.4)
- `ink` (auf Gold) #241D0B · `err` #E08A73 / #B4543C · `tickIdle` 16 % von tx / 18 %
- Radii: Karte 26, Segmented 21/18, Buttons 14, Pill 999. Spacing-Rhythmus: 14–16dp zwischen Blöcken, 22dp Screen-Rand.

## Typografie
- **Source Serif 4** — Transkript & Placeholder (die Worte sind das Gold). 20sp/1.62, Placeholder 22sp/1.5.
- **IBM Plex Sans** — Interface (Buttons 13sp Medium, Pill 12.5sp).
- **IBM Plex Mono** — Wortmarke, Status (11.5sp), Meta/Badges (9.5–12sp), letter-spacing wie oben.
- Fonts via Google Fonts herunterladen und als Ressourcen bundeln (keine Netzabhängigkeit). Fallbacks: serif / sans-serif / monospace.

## App-Icon
Beibehalten: Gold-Mic auf #1C1B1F. Adaptive Icon, Safe-Zone 66dp, Glyphe ~42 % der Fläche, Strichstärke analog 1.8/24 viewBox.

## Assets
Keine Bilder. Alle Icons als Vektoren (Material-Symbols-Stil, stroke 1.8): Mic (gefüllte Kapsel + Bogen), Stop (Quadrat 26dp r8), Copy, Share (Android-Share), X, Check. Im Prototyp-HTML als Inline-SVG referenzierbar.

## Files
- `ORO Prototyp.dc.html` — interaktiver Prototyp (alle Zustände, beide Themes via Tweaks, Motion live)
- `android-frame.jsx` — nur Geräterahmen der Vorschau, nicht Teil des Designs
