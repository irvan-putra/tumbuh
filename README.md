# Tumbuh

Public proposals and hypothetical economics. No model has been selected; no workshop is on sale; no signup, payment, customer-data collection, domain purchase or availability claim.

Open `index.html`, `economics/index.html`, `workshop-proposal/index.html` or `first-page-draft/index.html` via any static HTTP server. The pages use local HTML/CSS/SVG only, no build step, tracking or network calls except when following cited external links.

The roadmap is the [Roadmap (not built)](#roadmap-not-built): one line per item, each pointing at its issue.

## Contents
- `economics/`: seven models, historical estimates, both scenario charts, assumptions/rounding note, CSV and plain-text copy. Inputs dated 24 Oct 2026, not current quotes.
- `workshop-proposal/`: generic landing-copy proposal, disabled enrollment controls and explicit pilot-loss note.
- `first-page-draft/`: the original 24 Oct 2026 prototype of that landing page, moved here from Kaji and kept as written. Archived concept, not an active offer; controls disabled, nothing collected.

This repository contains the public proposal site and the Android app. The archived workshop draft that used to sit in Kaji is here now, at `first-page-draft/`. Personal biography and identifying context are excluded. No license or trademark rights are asserted by this publication.


## Android app

The Android project is in [`android/`](android/), with its original commit history and release tags retained. Its AGPL-3.0 license is in [`android/LICENSE`](android/LICENSE); this consolidation does not change the website licensing terms above.

Build from that directory with `cd android && ./gradlew testDebugUnitTest assembleDebug` using JDK 17 and Android SDK 35. The package ID remains `com.vanipy.tumbuh`; installed app data and signing identity are unchanged. No app feature or version change is part of this repository consolidation.

Android qualification, emulator and signed-release workflows are at the repository root under `.github/workflows/android-*.yml`. Pages deploys only the existing website files, never the Android source tree. Existing website paths are unchanged.

Historical downloads remain available in the source repository while the matching releases are preserved here. No repositories or release assets are deleted.

## Roadmap (not built)

- **Quick-shortcut pill for the Android app (idea).** While the app is running, a status-bar pill (an Android 16 Live Update, degrading to a normal notification below Android 16) as a quick shortcut back into it - handy for demos and follow-through nags - with a setting to turn it off. From the [Continue Reading pill](https://vanipy.com/kaji/continue-reading-pill/) note. Nothing built. Tracked as issue #1.

---

Built with AI assistance (Instinct and others). Not everything has been reviewed by Irvan.
