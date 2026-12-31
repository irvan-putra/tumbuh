# Tumbuh

Public proposals and hypothetical economics. No model has been selected; no workshop is on sale; no signup, payment, customer-data collection, domain purchase or availability claim.

Open `index.html`, `economics/index.html`, `workshop-proposal/index.html` via any static HTTP server. The pages use local HTML/CSS/SVG only, no build step, tracking or network calls except when following cited external links.

The roadmap is the [Roadmap (not built)](#roadmap-not-built): one line per item, each pointing at its issue.

## Contents
- `economics/`: seven models, historical estimates, both scenario charts, assumptions/rounding note, CSV and plain-text copy. Inputs dated 24 Oct 2026, not current quotes.
- `workshop-proposal/`: generic landing-copy proposal, disabled enrollment controls and explicit pilot-loss note.

This repository contains the public proposal site and the Android app. The 24 Oct 2026 workshop draft that used to sit in Kaji was merged into `workshop-proposal/`, illustration included, and its own page is gone. Personal biography and identifying context are excluded. This repository is licensed AGPL-3.0 (see [LICENSE](LICENSE)); no trademark rights are asserted.


## Android app

The Android project is in [`android/`](android/), with its original commit history and release tags retained. Its AGPL-3.0 license is in [`android/LICENSE`](android/LICENSE); this consolidation does not change the website licensing terms above.

Build from that directory with `cd android && ./gradlew testDebugUnitTest assembleDebug` using JDK 17 and Android SDK 35. The package ID remains `com.vanipy.tumbuh`; installed app data and signing identity are unchanged. No app feature or version change is part of this repository consolidation.

Android qualification, emulator and signed-release workflows are at the repository root under `.github/workflows/android-*.yml`. Pages deploys only the existing website files, never the Android source tree. Existing website paths are unchanged.

Historical downloads remain available in the source repository while the matching releases are preserved here. No repositories or release assets are deleted.

## Roadmap (not built)

- **Quick-shortcut pill for the Android app (idea).** While the app is running, a status-bar pill (an Android 16 Live Update, degrading to a normal notification below Android 16) as a quick shortcut back into it - handy for demos and follow-through nags - with a setting to turn it off. From the [Continue Reading pill](https://vanipy.com/kaji/continue-reading-pill/) note. Nothing built. Tracked as issue #1.
- **Notice an item carried too long, and offer the ask (idea).** An item that has stayed open and heavy for a set number of days, say 14 at weight 4 or 5, changes the widget's line from "start here" to the ask, with the draft the app already writes for "Ask for help". Tumbuh still reads nothing and sends nothing. From the [nine hopes](https://vanipy.com/kaji/nine-hopes/#ask-for-help-before-it-is-desperate) page. Nothing built. Tracked as issue #12.
- **A plan, and the first message it needs (idea).** A plan holds a person, a day and a place, and the app drafts the first message from them to edit, copy or share as it does with the other drafts. It still sends nothing. From the [nine hopes](https://vanipy.com/kaji/nine-hopes/#make-the-plan-and-send-the-first-message) page. Nothing built. Tracked as issue #14.
- **Commitments to self, and the journal they go in (idea).** One line and an optional day for something you promised yourself, with no weight and no area, and a journal screen that reads every self-commitment and its dated entries as a record rather than a score. From the [nine hopes](https://vanipy.com/kaji/nine-hopes/#stop-making-happiness-wait) page. Nothing built. Tracked as issue #13.

---

Built with AI assistance (Instinct and others). Not everything has been reviewed by Irvan.

- [#1 Quick-shortcut pill for the Android app](https://github.com/irvan-putra/tumbuh/issues/1)
- [#2 tumbuh: the Android badge rules go in the stylesheet all three pages already link](https://github.com/irvan-putra/tumbuh/issues/2)
- [#3 Android checks: the app's own code under a 100% coverage gate](https://github.com/irvan-putra/tumbuh/issues/3)
- [#4 Four app decisions from the Kaji review page](https://github.com/irvan-putra/tumbuh/issues/4)
- [#7 Mutation testing: PIT on the JVM unit tests, the gate and the first measurement](https://github.com/irvan-putra/tumbuh/issues/7)
- [#10 A wish: something the person wants to do, kept apart from the loose ends they owe](https://github.com/irvan-putra/tumbuh/issues/10)
- [#11 The tools coverage gate is red at 98: the two prettier guards have no test](https://github.com/irvan-putra/tumbuh/issues/11)
- [#12 Notice an item carried too long, and offer the ask](https://github.com/irvan-putra/tumbuh/issues/12)
- [#13 Commitments to self: a journal that is not another list of debts](https://github.com/irvan-putra/tumbuh/issues/13)
- [#14 Make the plan and send the first message: the draft, the person, the day](https://github.com/irvan-putra/tumbuh/issues/14)
- [#15 A price can be a question, on the seven-model economics page](https://github.com/irvan-putra/tumbuh/issues/15)
