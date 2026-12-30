# 😇 Oh My Marx

[![release](https://img.shields.io/github/v/release/am0ebe/oh-my-marx?label=release&color=b3261e)](https://github.com/am0ebe/oh-my-marx/releases)
[![license](https://img.shields.io/badge/license-GPL--3.0-e8b931)](LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-1d1230)](https://scagent.de/oh-my-marx/)
[![Forgejo mirror](https://img.shields.io/badge/source-Forgejo-1d1230?logo=forgejo)](https://git.scagent.de/am0/oh-my-marx)

*Read Marx like the Bible.* An Android app that serves Karl Marx's *Capital*, vol. 1, as a daily verse, with the
mechanics of bible apps: verse cards, the whole book to page through, reading plans, streaks, a stamp card, share
cards. Its **Hooked mode** labels every habit-forming trick the app plays on you.

Shared with friends outside the app stores.

<p align="center">
<img src="img/shots/today.png" width="180" alt="Today: streak and quote of the day">
<img src="img/shots/read.png" width="180" alt="The book reader">
<img src="img/shots/plans.png" width="180" alt="Reading plans">
<img src="img/shots/mine.png" width="180" alt="My Capital: level and badges">
<img src="img/shots/card.png" width="180" alt="A share card">
</p>

## Features

- 📖 **Verse of the day**: a quotable Marx sentence every day, with a short devotional and a "tomorrow?" question
- 📚 **The whole book offline** in 13 languages (English default, German original, 11 translated by a local LLM), with footnotes
- 🗓️ **Reading plans**, streaks, a stamp card and badges
- 🪝 **Hooked mode**: labels every habit-forming trick the app plays on you
- 👥 **Reading circles** (Kreis): read along with friends, comments, via a [Matrix](https://matrix.org) server
- 📤 **Share cards**: a verse as a picture
- 🎧 **Audiobook** (German + English, Android 10+): the app reads a page aloud, with lock-screen controls (download on demand)
- 🔔 Daily notification, home-screen widget, quick-settings tile, self-updater

## Install

Same steps as the download page **<https://scagent.de/oh-my-marx/>**, in the same order:

**1. Download the APK** (recommended: the app updates itself)

1. On your Android phone open **<https://scagent.de/oh-my-marx/>** ➡ tap **Download**
2. Allow installing from this source (once) ➡ **Install**
3. Play Protect may warn about an "unknown app" (normal outside the Play Store) ➡ **Install anyway**
4. Updates: the app tells you when a new version is out (notification + banner on Today) ➡ **Install** ➡
   confirm, your data stays. ⚙️ **Update automatically** = new versions install without asking (Android 12+)

**2. Or build it yourself** from this repo ([GitHub](https://github.com/am0ebe/oh-my-marx) or the
[Forgejo mirror](https://git.scagent.de/am0/oh-my-marx)): see [below](#build-it-yourself).

Every version stays downloadable under [Releases](https://github.com/am0ebe/oh-my-marx/releases), with its notes.

## Specs

| | |
|---|---|
| **version** | latest: see the release badge above · single source: `appVersion` in [`android/app/build.gradle.kts`](android/app/build.gradle.kts) · release notes in-app (⚙️) and on each release |
| **platform** | Android 8.0+ (`minSdk 26`), `targetSdk`/`compileSdk 36` |
| **stack** | Kotlin 2.4 · Jetpack Compose (Material 3) · Room · DataStore · WorkManager · Media3 (audiobook) · kotlinx-serialization |
| **build** | AGP 8.13 · Gradle 8.14 (wrapper) · JDK 17+ |
| **dependencies** | AndroidX (incl. Media3) + kotlinx only. No Google Play Services, Firebase, analytics or ads. HTTP via plain `HttpURLConnection`. Full list, pinned: [`sbom.cdx.json`](sbom.cdx.json) (CycloneDX). |
| **permissions** | `INTERNET` · `POST_NOTIFICATIONS` (daily verse) · `VIBRATE` · `FOREGROUND_SERVICE` + `…_MEDIA_PLAYBACK` (audiobook) |
| **languages** | English (Moore/Aveling 1887; default, or your phone's language if listed) · German (Marx's original) · IT · ES · PT · 中文 · عربي (RTL) · FR · RU · हिन्दी · বাংলা · اردو (RTL) · ID: everything incl. the whole book, translated from German by a local LLM (not a published edition) |
| **size** | ~16 MB APK (release, shrunk with R8; a debug build is ~25 MB), the whole book ships inside (works offline) |
| **package** | `de.strix.marxversion` · dev builds `….dev` install side by side |
| **license** | code [GPL-3.0](LICENSE) · book texts public domain |

## Build it yourself

**Easiest: Android Studio.** It brings its own JDK and Android SDK.

1. Install [Android Studio](https://developer.android.com/studio) and start it once (it downloads the SDK)
2. `git clone https://github.com/am0ebe/oh-my-marx` (or the mirror: `git clone https://git.scagent.de/am0/oh-my-marx.git`)
3. Android Studio ➡ **Open** ➡ pick the `android/` folder ➡ wait for the Gradle sync
4. Phone: Settings ➡ About ➡ tap *Build number* 7× ➡ Developer options ➡ **USB debugging** on ➡ plug in
5. Press ▶ **Run**. The app lands on your phone.

**Command line** (JDK 17+ and an Android SDK with platform 36 installed):

```sh
git clone https://github.com/am0ebe/oh-my-marx && cd oh-my-marx/android
export ANDROID_HOME=~/Android/Sdk      # where your SDK lives
./gradlew testDebugUnitTest            # unit tests (content, streak logic, circles, voice DSP)
./gradlew assembleDebug                # ➡ app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest --tests '*ShotsTest*' -Pshots --rerun   # headless screenshots (Robolectric) ➡ app/build/shots/
adb install app/build/outputs/apk/debug/app-debug.apk
```

Two tests walk the real app and act as ratchets (a new finding fails, known ones sit in a baseline file with a reason):
`DesignGuardTest` (raw colours and sizes outside `ui/ds/`) and `A11yAuditTest` (accessibility on 20 screens, at normal
size and at font scale 200 %: unnamed buttons, touch targets under 48 dp, screens without a heading, text contrast
measured from the rendered pixels, text cut off at 200 %). The audit writes `app/build/a11y/report.txt` and a
screenshot per screen at 200 %. It can't hear TalkBack: check the spoken order on a phone.

The release build (`./gradlew assembleRelease`) is shrunk with R8 (names stay readable, see `app/proguard-rules.pro`)
and ships a baseline profile. Test a release APK on a device or emulator before you hand it out: unit tests run the
unshrunk code.

#### Emulator: speed numbers and the baseline profile

Two scripts need a running emulator (never a real phone: both wipe the app on it). Once, with the Android SDK's
command-line tools (`$ANDROID_HOME/cmdline-tools/latest/bin`), about 2.5 GB:

```sh
sdkmanager "emulator" "system-images;android-35;default;x86_64"
avdmanager create avd -n omm35 -k "system-images;android-35;default;x86_64" -d pixel_6
```

Start it headless (needs `/dev/kvm`; it takes 3 to 7 GB of RAM, so stop it when you are done):

```sh
$ANDROID_HOME/emulator/emulator -avd omm35 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 3072 -cores 4 &
$ANDROID_HOME/platform-tools/adb wait-for-device shell 'until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 2; done'
$ANDROID_HOME/platform-tools/adb -s emulator-5554 emu kill     # stop
```

- Numbers: `bin/perf_bench.sh --run --apk before.apk --label before`, then the same with the other APK, back to back
  on a quiet machine. Cold start (first frame, content on screen) and janky frames, median of 10. They only compare
  two builds with each other: an emulator is not a phone.
- New baseline profile (after a new screen or a changed startup path): `./gradlew :app:assembleRelease -PnoShrink` ➡
  `bin/baseline_profile.sh --run` ➡ `./gradlew :app:assembleRelease`. The profile has to be captured on the unshrunk
  build (it names classes and methods as they are in the source); the script refuses a shrunk APK.

New Compose test? Create the rule with `effectRule` (`createAndroidComposeRule<X>(effectRule)`). The library default runs
effects unconfined, so a `withContext(Dispatchers.Default)` inside the UI resumes on a worker thread and crashes the
test at random (`EffectThreadTest` shows it).

Your build is signed with your own key, so it installs as its own app next to the official one. Comments and
reading circles need a server token that isn't in the repo; everything else works the same.

## Online bits

Bookmarks, notes, streak and settings stay on the phone. Three things talk to `scagent.de` (a small server in
Germany): the update check (reads `version.json`), the anonymous *read along* counter
([`server/omm_api.py`](server/omm_api.py), ~200 lines of Python stdlib: page keys + a daily random token, no IPs) and,
once you use them, comments and reading circles (a [Matrix](https://matrix.org) homeserver, what it needs:
[`server/SERVICE.md`](server/SERVICE.md)). *Read along* is always on since 0.10.0 (no switch).

### Known gaps

- The comment server's registration token is compiled into the APK. It only keeps drive-by bots out.
- Circle chats are not end-to-end encrypted.
- The comment server (continuwuity) keeps one IP address per device of a comment account: the last one it saw,
  overwritten on each use, no history. It has no time limit: the IP goes only when that device is removed on the server.
  The web server in front logs an IP only when a comment account is registered, for at most 48 hours.
- Releases are signed with one fixed key; `bin/lib.sh` pins its certificate, and nothing is uploaded with another one.
  Your own build uses your own key (it can't update the official app, Android would refuse it).
- *Read along* cannot be switched off (anonymous daily token, no IPs).

## Layout

```
android/          Android Studio project (module app)
  app/src/main/java/de/strix/marxversion/
    MainActivity.kt   1 Activity · top bar + tabs · NavHost
    ui/               Compose screens: Today (cards), Read (book), Plans, Circle, My Capital, Settings, Hooked
    data/             Room DB · DataStore · assets JSON · i18n · counter · Matrix · update check
    logic/            pure Kotlin: verse of the day, streak, holidays, voice DSP ➡ unit-tested
    notify/           daily notification · widget · quick-settings tile · update worker
bin/              content pipeline (Python + local LLM via ollama) · deploy.sh (dev) · ship.sh (release)
data/             pipeline intermediates: verses, alignment, scores, translations
server/           counter API · Matrix config · SERVICE.md (what the server side needs)
notes.md          design notes + decisions (my own shorthand)
```

Pipeline: `fetch.py` ➡ `split.py` ➡ `align.py` (DE⬄EN) ➡ `score.py` + `rank.py` (LLM picks quotable verses) ➡
`build.py` (app JSON) ➡ `andacht.py` (devotionals) + `tease.py` (one "tomorrow?" question per plan day) ➡ `translate.py` (quotes, devotionals, plan texts, UI: 11 languages) ➡
`translate_full.py` + `--export` (the whole book + footnotes, ~6-9 h on a local GPU).
`font_subset.sh` cuts the 5 Literata styles the app uses (Latin, Greek, Cyrillic) from the original variable fonts.
`eggs.py` draws the 30 holiday icons ("eggs") once in Python and writes the Android vectors (shown in the app on each holiday) and a preview gallery (`img/eggs/gallery.png`).

### Versions and releases

There is one version number: `val appVersion = "x.y.z"` in `android/app/build.gradle.kts`, the last shipped release.
Nobody edits it by hand: `bin/ship.sh` bumps it. Two channels, two apps on the phone:

| | script | version | goes to | phone |
|---|---|---|---|---|
| 🧪 dev | `bin/deploy.sh` (`-a` = also install over wireless adb) | last number out + 1, counted by itself, e.g. `1.2.1`, then `1.2.2` | `scagent.de/oh-my-marx/dev/` (also the 🧪 Dev tab on the page) | "Oh My Marx DEV" (`….dev`), updates itself |
| 📦 stable | `bin/ship.sh` | the live dev build's number, e.g. `1.2.4` | `scagent.de/oh-my-marx/` + git tag + GitHub release | "Oh My Marx" |

Both channels share one number line: every dev build is the last number + 1, and a release takes the number of the dev
build that was approved. So stable numbers have gaps (1.1.0 ➡ 1.2.4), and `appVersion` lagging behind the DEV app is
normal: it only moves when you ship. Phones compare the version code (minutes since 2026-01-01), never the name.
`versionCode` = minutes since 2026-01-01, so every build counts as newer and switching channels never needs a
downgrade. The only update path is the app's own updater: hand-installed APKs get a check on app start +
daily, a notification and a one-tap install. After that first install, ⚙️ "Update automatically" lets the app
update itself silently on Android 12+. Stores keep their own job: they update it themselves. The DEV app follows `scagent.de/oh-my-marx/dev/`.

**How to ship** (TL;DR):

- 🧪 DEV, any time: `bin/deploy.sh` ➡ `…/dev/` ➡ the DEV app (its own updater) picks it up · no commit, no tag
- 📦 stable: write the `Release("0.10.0", …)` notes on top of `ui/Changelog.kt` ➡ commit + push ➡
  `bin/ship.sh 0.10.0` (or `minor` / `patch`: bumped from the last tag) ➡ APK + page + tag + GitHub release
- the version you pass = what the DEV app already shows, without `-dev…`

Release cycle:

1. Code ➡ `bin/deploy.sh` ➡ phone: open the DEV app ➡ notification / Today banner ➡ **Install**
2. QA on the phone (feature tour: `notes.md` § QA checklist) ➡ fix ➡ back to 1
3. New or changed UI strings? `bin/translate.py --only ui` (a few short ones: write them by hand in `data/i18n/hand_ui.json`, then `bin/translate.py --export-only`) · new plan days? `--only a x` (`bin/check_langs.py` refuses the ship otherwise)
4. Before a stable ship, two checks that no CI run does:
   - chat against the live server: `bin/matrix_e2e.py` and `bin/matrix_e2e.py --app` (the real app UI under Robolectric; makes test accounts, so one run per 10 minutes, clean up with `--cleanup`)
   - the shrunk release build on a device or emulator: `cd android && ./gradlew assembleRelease` ➡ `adb install -r app/build/outputs/apk/release/app-release.apk` ➡ open Today, Read, a chapter, ⚙️ (unit tests and the DEV app run the unshrunk code)
5. Add `Release("0.9.0", …)` on top of `ui/Changelog.kt` (in-app notes, GitHub release, download page)
6. Commit + push ➡ `bin/ship.sh minor` (features), `patch` (fixes only) or an exact `X.Y.Z`: bumps, commits, pushes, tags, publishes.
   Refuses on a dirty tree, an unpushed HEAD, a missing changelog entry or an already-shipped version

## bin

Every script answers `--help` (why · what · examples) and does nothing else when asked.

| script | what it does |
|---|---|
| `fetch.py` | downloads the raw Kapital html (MEW 23 German, Moore/Aveling English) into `data/raw/` |
| `split.py` | MEW html ➡ one numbered paragraph ("verse") per line in `data/de.jsonl` |
| `frac.py` | MEW fractions (`2<SUP>1</SUP>/2`) ➡ "2½" for `split.py` · `--migrate` carries a text fix into every file keyed on the German text |
| `book_jobs.py` | whole-book German audio jobs (one file per chapter, verse ids, read-aloud text) for the voice renderer |
| `book_pack.py` | rendered audiobook → one zip per chapter + `manifest.json` for the in-app download (`-k` bitrate, dflt 12) |
| `sounds.py` | synthesizes the app's 3 tiny sounds (page rustle · stamp thud · badge chime) into `res/raw/` · fixed seed, same bytes every run |
| `align.py` | pairs each German paragraph with its English one(s) ➡ `data/verses.jsonl` |
| `score.py` · `rank.py` | local LLM rates every verse, then picks the best quotes per section |
| `retag.py` | second, narrow LLM pass: the 0-2 topics a verse is really about (weighted) ➡ the "What bugs you?" chips · `--stats` · `--peek N` (N quotes per chip: do they fit?) |
| `build.py` | all of `data/` ➡ the app's `assets/content/*.json` + reading plans |
| `andacht.py` · `tease.py` | local LLM writes the daily devotional and the "tomorrow?" question per plan day |
| `translate.py` | app texts ➡ 11 languages (local LLM, cached) · `--export-only` rebuilds the files without the LLM · hand-written UI strings and pure rewordings live in `data/i18n/hand_ui.json` (they win over the cache) |
| `translate_full.py` | the whole book + footnotes ➡ one language (hours, resumable) |
| `check_langs.py` | ship guard: every menu language is complete and free of translation junk |
| `slips.py` | lists every translated text that fell out of its language (wrong script, half-Latin word, German left standing, JSON) or tells the neighbouring paragraph instead of its own · `check_langs` runs it |
| `reslip.py` | asks the local model again for exactly those texts, keeps only clean answers · `--meaning` also compares every paragraph's meaning with its German source and the neighbours (run it after a big translation) · `--gloss` translates the editors' ⟨German⟩ glosses (`gloss.json`, corrections in `gloss_hand.json`) · `--hand` applies `data/i18n_full/hand.json` |
| `ktstr.py` | not a command: the one decoder for Kotlin string literals that `check_langs`, `translate` and `notes` share |
| `jsonl.py` | not a command: how the scripts read and write `data/*.jsonl` · a run that was killed mid-line costs that one line, rebuilds replace all their files at once |
| `gpu_night.sh` | waits until the shared GPU is free, then runs one LLM job + `check_langs` (for `at` night runs) |
| `matrix_e2e.py` | end-to-end smoke test against the live Matrix server (test accounts, comments, reading circle, photo upload + authenticated download) · `--app` = the real app UI does it · `--buddy CODE` = a bot joins your reading circle and answers live (phone test without a 2nd phone) · `--cleanup` · refuses before the server's signup rate limit |
| `eggs.py` | the 30 holiday icons ➡ Android vectors + preview gallery |
| `font_subset.sh` | cuts the 5 Literata styles the app uses |
| `notes.py` | one version's release notes from `ui/Changelog.kt` |
| `book_web.py` | the book as small per-chapter files for the shared-passage page `scagent.de/oh-my-marx/b/?v=13,105` (readable in any browser, no app needed) · uploaded on every publish |
| `voice_up.py` | checks the AI voice packs with the app's own rules (size, hash, zip contents, ids, how many clips still match the text) · `-u` uploads them, manifest last |
| `deploy.sh` · `ship.sh` | DEV build to the phone · stable release (both = [`appkit/tool/apptool`](appkit/README.md), the shared app kit) |
| `sbom.py` | the software bill of materials [`sbom.cdx.json`](sbom.cdx.json) (CycloneDX 1.5): every third-party module in the release APK, read from the Gradle lockfile · `--write` after a dependency change, `--check` runs in the tests · scan it: `trivy sbom sbom.cdx.json` |
| `perf_bench.sh` | cold start and scroll numbers of one APK on an emulator (median of 10, fresh install and with the profile compiled) · run it on two APKs back to back to compare them |
| `baseline_profile.sh` | walks the release app on an emulator and writes `android/app/src/main/baseline-prof.txt`, the list of code Android compiles right after install (faster first start) · wants the unshrunk build (`-PnoShrink`), refuses a shrunk one · `--run` to do it, re-run after big UI changes |
| `test_bin.py` | tests for the scripts above |

## Sources

- **German:** Karl Marx, *Das Kapital* vol. 1, 4th ed. 1890 (ed. Engels), text and page numbers as in MEW 23 (Dietz),
  via the archived mlwerke.de
- **English:** Samuel Moore & Edward Aveling 1887, via marxists.org
- **Portrait:** J. J. E. Mayall, London 1875
- all public domain · quote picks, devotionals and the other languages are generated with a local LLM (Qwen3);
  quotes are always Marx's verbatim sentence
- **IT · ES · PT · 中文 · عربي · FR · RU · हिन्दी · বাংলা · اردو · ID:** the whole book + footnotes translated from the German by that LLM, with a glossary of
  the standard terms per language. Not a published edition: it may stumble

## Credits & contact

Proudly vibe-coded by a centaur: **am0ebe** (human: ideas, taste, testing) + **Claude Opus 5.5** in Claude Code
(Anthropic: most of the typing). Translations by Qwen3, locally on an RTX 3090 Ti.

Feedback, bugs, ideas: **omm@scagent.de** or open an issue.
