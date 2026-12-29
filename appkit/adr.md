# adr — appkit 🧩
_Code says **what**, this file says **why**. If code and a decision disagree, that is a bug in one of them: flag it, don't silently fix either side. Template v2.2 @1120 (vibe++ D-014, D-015, D-023). `mkpr` copies this file into new projects. Converting old records: [adr_convert.md](../vibe++/adr_convert.md)._

## 🎯 Intent
- 🦠 @1122: "It's all about having different reusable components we can use more often. E.g. chat. Or updater." The kit holds everything general from building our apps (omm, cali, the next one), so app 3 starts from the kit, not from a copy of app 1.
- Four shelves: **tool** (`apptool`: ship + deploy) · **templates** (README, web page) · **lessons** (what we learn while developing apps, like a refl / distill) · **core code** shared between the apps (updater, chat, …).
- Good = a new app gets ship, deploy, page, README, updater by config, and a fix in a component lands in every app.

## 📐 Requirements and limits
- Must, must not, limits (money, privacy, hardware, tokens, time).

## 🧩 Architecture (current state)
- Components, data flow, interfaces, where state lives. Mermaid is fine.
- 🔥 Hot files: one owner at a time; parallel lanes never split these.

## 🧾 Decisions
_Newest on top. Append only: never delete, supersede instead. Rules below the examples._

### D-015 @1229 · A tapped Install always gets Android's question; the update test walks the ways people really update · Proposed (omm via M8 #804, 🦠 "updates just work out of the box")
- **Context:** `installSession` asked Android for an install without a question on every tap. The first in-app update after a browser install still showed the question (we were not the installer yet). From the second one on, Android could take the silent path. That path was refused on a real GrapheneOS phone (omm D-083), and a refused tap had no second try. The test never saw it: every case started from one fresh `adb install` and did one update, on Android 15 only.
- **Decision:** `bg = false` (a tap) sends `USER_ACTION_REQUIRED`; only the background worker, which has a notification as its way out, asks for a silent install. `update_test` gets five cases: browser install, then every version in the app one by one, then the browser on top · the second in-app update still asks · another app owns the updates (Android 14+) · an older copy in a second user profile · another key: save, uninstall, bring back (`--save`, only for apps that have it).
- **Also new:** `details` ends with reason code, app id and profile, and names the Android build · `reportMail` = the same lines as a mail the user sends · `noteVersion` / `arrivedFrom` = "update worked: 1.2.4 ➡ 1.2.5" · `core/rescue` `saveToDownloads` + `readCapped` = a saved file that outlives an uninstall, one tap, read back before the app says "saved".
- **Why:** one more tap is a small price, a dead end costs all data. A tap can always show a question, so there is no reason to try the riskier path there.
- **Alternatives:** try silent first and ask when it is refused (two paths, and the refusal is only visible on such a phone) · detect GrapheneOS (fragile, other systems may do the same).
- **Limits:** builds before this one keep the old behavior for their next update. GrapheneOS itself has no emulator image here, so its own rules stay untested; Android 17 QPR2 (its base) is.
- **Check:** `UpdateTest.aTappedInstallAlwaysAsks` · `cameFromNamesTheOldVersion` · `update_test` "still asks".

### D-014 @1227 · The update test tells the app's data script which case it is in · Proposed (cali via M8 #793, 🦠 "goon")
- **Context:** cali needed one case "an update and a damaged database file at once". The test calls the app's script only with `seed` and `check`, the same for every case, so the script could not stage anything for one case only. A damaged file under every case would lose the plain case (healthy file, update, data still there), and under an in-app update it is no test at all: the old app starts first and Android deletes the file before the new build is on the phone.
- **Decision:** `update_test` puts the name of the running case into the environment (`UPDATE_CASE`, e.g. `green page-apk 0.2.8 ➡ 0.2.9`; empty outside a case). A script that ignores it works as before.
- **Why:** one line, no new verb, no second emulator run. The script decides by the words in the name (`page-apk` = the new apk is installed over an app that is not started in between).
- **Alternatives:** a flag for the whole run (two runs of the gate, twice the emulator time) · the script counts its own calls (breaks with `--only`) · a third verb `damage` called by the kit (the kit would have to know what "damaged" means for an app).
- **Check:** cali `bin/update_data.py` damages the file in the `page-apk` cases; its gate run for DEV 0.2.9 is green with them (cali adr D-210).

### D-013 @1227 · A damaged database never costs a user their data: `core/rescue`, the app only lists its tables · Proposed (omm via M8 #791, 🦠 "goon"; built in omm as its D-124, reviewed by cali #787)
- **Context:** Android answers a damaged SQLite file by deleting it and starting empty, without a word. omm built a rescue for its notes; cali has the same hole for its trainings. omm's version knew three flat tables. cali has auto numbers, sets that hang on a training, rows the user deletes, and ten schema versions.
- **Decision:** the kit owns everything that is not about one app: check before the first query, set the file aside, copy of the last start, walk through the write log, fill in one transaction, popup state, restart, zip. An app gives a list of tables (`Table`): key, auto number, which column points to which table, whether rows are ever deleted, a `clean` for nonsense and old schemas, and `both` for the only question the kit cannot answer (two rows, nobody knows which is newer). Which file is later is decided by the order of the files, never by a time stamp.
- **Auto numbers:** after a fresh start number 1 is a different row. Rows from an earlier life of the database get a new number when theirs is taken, and their children follow. A row that was deleted and saved again under the same key counts once, with its own children only.
- **Why plain SQLite and no Room class:** works for any schema, reads files of older versions, and the kit test needs no code generator.
- **Alternatives:** each app copies the file (two copies drift; four edges were found after the first version) · let Room open and migrate the old copy (fails on exactly the damaged file) · tables found by themselves from the schema (cannot know what may come back, what is stale, what a key means).
- **Limits:** in a damaged file nobody can tell deleted from lost, so a row deleted since the last start can come back · same key used again before a rescue came through: the new row stays, `Report.lost` counts the old one · a table that is not listed is not brought back.
- **Check:** `:rescue:testDebugUnitTest` (31, a toy travel diary with 5 tables, not an app's schema) · omm's own 22 on its real tables · cali's table list ran once against its schema 10 (all 13 tables back) · [how to plug it in](core/rescue/README.md).

### D-012 @1227 · update_test never waits for a lock its own parent holds, and no wait for the heavy lock is endless · Proposed (cali via M8 #780, 🦠 "goon")
- **Context:** `update_test` takes the box's heavy lock itself. cali started `flock /tmp/tow_heavy.lock bin/deploy --web`: the outer `flock` held the lock, the test inside asked for the same lock with a new handle and waited for its own parent. Nothing could end it. It printed "still waiting" for 30 minutes and another crew was stuck behind it.
- **Decision:** before it waits, the test looks up (`lock_above`). A handle on the lock file came down from a parent (`flock LOCK cmd` passes it on) ➡ the lock is already held for this run: it says so and goes on under it. A parent is `flock LOCK …` but the handle is closed (`flock --close`) ➡ it stops at once and says to start without the outer flock. Otherwise it waits in the real line as before, and the wait ends red after `HEAVY_WAIT_S` (default 5400 s) with the command that shows who holds the lock. `--lock-only` runs just this step.
- **Why:** going on under the parent's lock is safe (it is exclusive and held for us) and costs the caller nothing; an endless wait is the one outcome nobody can see from outside. 90 minutes: a full line of crews took 40 minutes on the same evening, so a shorter limit would fail honest waits.
- **Alternatives:** stop in both cases (a deploy that could have run is thrown away) · check in `apptool deploy` (a second place for the same rule, and `update_test` run by hand would still hang) · poll with a non-blocking lock (loses the place in the line).
- **Check:** `tool/test_apptool.sh -o lock` (7 cases: free · under flock · through two shells · under `flock --close` · held by another job with a 2 s limit · a wait that gets the lock · free again).

### D-011 @1226 · One plain number line for DEV and stable: every DEV build is the last number + 1, no date, no suffix · Accepted (🦠 via M8 #747: "just bump 1.2.0 to 1.2.1, no need 4 th date string. Same 4 all apps!")
- **Y:** `1.2.0-dev.1226.1347` cannot be read out, remembered or compared by a person, and nobody saw which build was newer. The app's name, icon and id already say DEV.
- **Dc:** `apptool deploy` names a build itself: highest number that is out (live stable, live DEV, tags `v*` and `dev-v*`, `appVersion`, local page) + 1 in the last place. Old date names count by their x.y.z, so 1.2.0-dev.1226.1347 is followed by 1.2.1. A live `version.json` that cannot be read = no deploy (a dry run warns and counts from here). Stable takes the number of the live DEV build, the one the owner approved: `apptool ship` with nothing else; `X.Y.Z` when DEV has moved on; `patch|minor|major` count from the highest number out. Never lower than the last release.
- **Why safe:** phones never compare names. The updater and Android compare `versionCode` (minutes since 2026-01-01), which always rises (`UpdateTest.plainNumbersReachOldBuilds`, `update_test` offers the real name to the old apks).
- **Alt:** cali D-193 (a number per day, `-b2` for the same day, a tag per build; superseded by this, its `dev-v*` tags still count) · a counter file in git (a commit per deploy).
- **Effects:** stable numbers have gaps (1.1.0 ➡ 1.2.4). An app must not look for `-dev` in its version name: ask for the app id instead. `-a` only builds are not published, so the next build can have the same number (the code still differs).
- **Ck:** `tool/test_apptool.sh -o DEV` · `apptool deploy -n` prints the next number.
- **Also in 0.6.0 (#747, 1 screenshot = diagnosis):** `Update.details` (installed and new version, both keys as 8 characters, Android's words, Android version, installer) · `Update.key8` · `Update.pageWithInstalled` (version and key behind `#`, never sent to the server) + `key_note` on the page, which compares the keys · `update_test` case "left open": an app that stayed open must offer the newest build.

### D-010 @1226 · No upload without a certificate gate, a real update on an emulator and a look at the live page afterwards · Accepted (🦠 via M8 #730, built in omm)
- **Y:** a rebuilt box had no signing key, gradle made a new one silently, two DEV builds went out that no phone could install over the old app. Every test was green: none looked at the certificate, none asked Android.
- **Dc:** opt-in config in `bin/lib.sh`: `SIGN_KEY` (keystore path) + `SIGN_CERT` (its sha256). Set ➡ `deploy` / `ship` stop before the build if the file is missing, pass `-PsignKey=<file>` to gradle, then check the finished apk: certificate = pinned = the live apk's, versionCode higher, same app id. Anything unreadable = no. After the upload `live_check` reads the channel from outside; red ➡ the old page + `version.json` are put back, nothing is tagged. `UPDATE_TEST` = a command that must be green before every upload (`tool/update_test`: the apks people have now ➡ the new one, on an emulator, data must survive, plus red paths). `apptool check` = both live channels, for a nightly job. A live DEV build with a known wrong key is replaced with `deploy --heal <its cert>`; a release has no such flag. The updater names why Android refused (`Update.refused` · `refusedText`).
- **Alt:** a gate that is on by default (rejected: an app without the two values would stop deploying on its next pull; it gets a loud line instead) · trusting gradle's config (rejected: that is what failed).
- **Effects:** apps set the 4 values + read `-PsignKey` in their `signingConfigs` (README § gate). `rsync -c` for page + `version.json`: same length and same second made rsync skip a new file.
- **Ck:** `tool/test_apptool.sh` 179 ✔️ (gate half: real apks signed with throw-away keys, wrong key · unsigned · old versionCode · other app · broken live json · rollback) · `UpdateTest.refusedNamesTheReason`.

### D-009 @1211 · The apk download survives a bad fon link and the user always sees why it stopped · Accepted (appkit crew @1211, 🦠 order via M8 #597)
- **Y:** 🦠: "DL in app new version failed a couple of times with Cali and omm (also worked once)". `Update.download` was 1 plain GET: no retry, no resume, no status or length check. A 33 MB apk over a phone link failed on any wifi ➡ mobile switch, stall or 503, and a body cut short counted as done ➡ sha256 mismatch. The apps showed one generic line and only the web page as a way out.
- **Dc:** `Update.fetch` retries `TRIES` (6) times with backoff 1 · 2 · 4 · 8 · 15 s and resumes from `<apk>.part` with `Range` · done = byte count matches · 404 ➡ re-read version.json once and take the current build (apptool keeps 3 apks, a stale `latest` pointed at a deleted one) · one download at a time (worker + dialog share the dir) · `Update.start/stop/load` = state in the process scope (closing the dialog no longer kills it) · `Why` + `failText` + `progressText` (MB + ETA) = what the app shows, Retry resumes. `download(ctx, l, (Float) -> Unit)` stays for 0.3.x callers.
- **Alt:** Android `DownloadManager` (rejected: needs a notification + public storage or extra perms, its resume rules are opaque, result file must still be copied for the PackageInstaller session). OkHttp (rejected: new dependency for the same 80 lines).
- **Effects:** the apps' dialogs must switch to `start/load/failText/progressText` for the Retry + ETA part (omm + cali crews, routed by M8 #597). Until then the old `download` call already gets retry + resume.
- **Ck:** `DownloadTest` (20, raw local server: cut · stall · 503 · 404 · no-Range · short body · cancel · 404 re-read · bad resumed part · sha · 2 at once · start/stop/load incl the stop race · ETA · texts) · red evidence @1211: the old loop copied 1:1 into `fetch` = 10 of the first 12 ✗ (cut-short body came back as "done") · `./gradlew :selfupdate:testDebugUnitTest` from an app · cali 371 + omm 229 unit tsts green on it.

### D-008 @1210 · No Obtainium anywhere in shipped kit files, kit versions are git tags · Accepted (🦠 @1210 via M8 #567)
- **Y:** 🦠: "no obtainium anywhere (not in Cali/omm normal or Dev)". D-007 removed the code paths, but the word stayed in template comments, the README and test fixtures, so apps copying a template still carried it.
- **Ctx:** apps pull the kit by subtree and had no fixed kit version to name; `apptool -V` was still 0.2.1 although D-007 removed `oblink` and `Via.OBTAINIUM` (an API break for any app that still calls them).
- **Dc:** the word is gone from everything an app copies or runs (`templates/` · `core/` · `tool/` · README). History keeps it (adr, lessons, eos). `tool/test_apptool.sh` keeps `hasnt "obtainium"` as the guard that the page never shows it again. apptool 0.3.0 + git tag `v0.3.0` = the version apps pull.
- **Alt:** scrub history too (rejected: append-only adr, lessons cite the real cause). No tag, only `-V` (rejected: M8 needs one name to relay, `git subtree pull … v0.3.0` pins it).
- **Ck:** `grep -rniI obtainium core templates tool README.md` = only the test guard · `test_apptool.sh` 110 ✔️ · tag `v0.3.0` on origin.

### D-007 @1205 · Obtainium dropped, the in-app updater is the only update path · Accepted (🦠 @1205)
- **Y:** 🦠 finds the in-app updater enough and simpler. Obtainium needed a version-regex link (`oblink`), a 1st-KiB hash guard in `deploy`, a special `Via.OBTAINIUM` branch and extra page + README sections.
- **Ctx:** #327-era order was "APK + in-app update 1st, Obtainium 2nd". Pages keep both channels: stable and DEV.
- **Alt:** keep Obtainium as a quiet "also works" (rejected: still has to be tested and explained). Keep `Via.OBTAINIUM` for old installs (rejected: an Obtainium-installed app now updates itself like any non-store install).
- **Effects:** removed `oblink`, the deploy 1-KiB guard, `Update.obtainiumRefresh`, `Via.OBTAINIUM`, page + README Obtainium sections. Kept: the 1st-entry APK stamp in `app-version.gradle.kts` (harmless, comment reworded).
- **Ck:** `tool/test_apptool.sh` green · `grep -rni obtainium` only in history (lessons, adr).

### D-006 @1203 · apptool has no shell alias · Accepted (appkit crew @1203, 🦠 order via M8)
- **Y:** `2k` (set @1127) went to kb's ktool; 🦠 had not used it and doubted the kit needs a 2-letter alias. Apps already wrap apptool in their own `bin/` scripts (omm `deploy.sh` · `ship.sh`), and the kit path `./appkit/tool/apptool` is the same in every app (D-002).
- **Alt:** another `2<letter>` (rejected: one more name to remember for a rarely typed path).
- **Ck:** `grep -n apptool ~/dotfiles/.common.sh` = 0 · README § bin + § 🤖 Agents name no alias.

### D-005 @1129 · The kit repo stays private until 🦠 has checked the overview and decisions · Accepted (🦠 @1129 via M8 #424)
- **Y:** 🦠 wants to read what the kit is and why (dc_1129.md § 💬 answers + D-001..D-004) before anyone outside can see it. Apps don't need a public kit: each one keeps its own copy (D-002).
- **Effects:** omm is public on GitHub and holds a copy at `appkit/`, so that copy's code can already be read there. This decision covers only the Forgejo repo.
- **Ck:** Forgejo `am0/appkit` visibility = private · going public = 🦠's word first (ask tier).

### D-004 @1127 · Apps pull the kit from the Forgejo remote, not the local path · Accepted (appkit crew @1127, 🦠 order via M8 #385)
- **Y:** `~/gopro/go/pr/appkit` exists only on tow; the Forgejo url works on any box with the ssh key, so a 2nd box can pull kit updates. git subtree stores no source, so the switch is only the command apps run.
- **Cost:** A kit fix must be pushed to Forgejo before an app can pull it (push = ok-tier, so: commit ➡ push ➡ pull).
- **Alt:** keep the local path (rejected: tow-only) · `git remote add appkit` in each app (rejected: one more per-app setup step for the same url).
- **Ck:** `git ls-remote ssh://git@git.scagent.de:2222/am0/appkit.git main` = local `main` · README § 🔄 + § adopt: no local path as subtree src · `git subtree pull` from the url works in a scratch cali clone.

### D-003 @1122 · apptool has its own test and never dies without a word · Accepted (cali crew @1122, M8 #335)
- **Y:** apptool ships every app, yet it was only tested by hand. Its first deploy from a clean tree exited 1 with no output, because a page hook ended non-zero under `set -e`. A test with a fake build catches that class in 8 seconds, and an `ERR` trap names the function, line and command of any other silent death.
- **Scope:** `tool/test_apptool.sh` runs the real apptool against a throw-away app: fake `gradlew`, local folders (`PUBLISH_HOST=""`, `WEB=file://…`), no network, no phone. Not covered: the real Gradle build, `ssh vps`, the GitHub release step, `ship -k` (needs a JDK).
- **Cost:** A hook that relied on a failing command being ignored now prints a 🐛 line; the exit code is unchanged.
- **Alt:** Wrap `page` in `|| { … }` (rejected: that switches `set -e` off inside the hook, so a half-rendered page would upload) · test through each app's wrapper (rejected: needs a 1-minute build per case).
- **Ck:** `tool/test_apptool.sh` green (118 checks) · case "a hook th dies says where" is red without the trap.

### D-002 @1122 · 🏛️ The kit lives in this repo and every app vendors it at <app>/appkit/ with git subtree · Accepted (omm crew @1122, 🦠 order via M8 #327 + #329)
- **Y:** Same path in every app, so app code never changes when the kit moves; a vendored copy lets public clones and CI build from one checkout. Full record (alternatives, no-behavior-change proof): [omm D-079](../omm/adr.md#d-079).
- **Ck:** `git -C ../omm log --oneline -- appkit` shows the subtree add · omm 149 unit + lint + py green on the vendored copy.

### D-001 @1122 · 🏛️ appkit is four shelves — tool, templates, lessons, shared core code · Accepted (🦠 @1122 via M8)
- **Y:** 🦠's words: not only the ship / deploy tool, also templates for README and web page, notes on anything we learn when developing apps ("like a refl / distill"), and core code that can and should be shared (chat, updater, …). Reusable components we use more often.
- **Scope:** Android apps of ours (omm · cali · next). In = general, proven in one app, wanted by a second. An app stays config (package · name · page url · key path); no app names inside the kit.
- **Cost:** Two or more apps depend on one kit: a kit bug breaks all of them, and a kit change needs every app's tests green.
- **Alt:** Keep copying per app (rejected: copies drift, a fix lands in one app only) · tool-only kit (rejected by 🦠 @1122: too narrow).
- **Ck:** omm consumes the kit with its tests green (m8 order 327) · cali adopts (m8 order 328) · `ls pr/appkit` shows the four shelves.

### D-00X @MMDD · <Outcome: what is now true> · Proposed
- **Y:** One or two sentences.
- **Scope:** _(optional)_ Where it applies, and where it does not.
- **Cost:** _(optional)_ What we give up or pay (size, speed, money, a lost option).
- **Alt:** _(optional)_ Rejected options, each with a short "why not".
- **Prev:** _(optional)_ The decision this one supersedes: D-000.
- **Ck:** _(optional)_ Test, file or command that proves the code still fits.

### Rules
- **Title = outcome**, not topic. ✔️ "Tap turns the page; double-tap opens the menu" · ❌ "Gestures swapped".
  - No ` · ` inside the title: `bin/adr` splits the heading on it.
- **Status is written out, never inferred:**
  - `Proposed` — waiting for 🦠. Put the choices in an **Options:** field, one sub-bullet each, recommendation marked `(rec)`; **Y:** explains only the recommendation.
  - `Accepted (🦠 @MMDD)` — who accepted, and when. Add `via M8 #NNN` if relayed. A crew's own call: `Accepted (crew @MMDD)`; another crew's: `Accepted (kb crew @MMDD)`.
  - `Superseded by D-NNN` — keep the entry, change only the status.
  - Split or partial: join with `;`, e.g. `Accepted (🦠 @1120); hold part superseded by D-065`. 🚫 ` · ` inside a status.
- **Y** is required. Everything else only when it helps a reader who comes back cold.
- **Field order:** Y · Options (Proposed only) · Ctx · Scope · Cost · Alt · Effects · Lock-in · Prev · Ck (skip the ones you don't need).
- **Link to a decision as `adr.md#d-002`** (kb D-046: the KB site gives every decision heading that id). It survives title and status changes; a long `#d-002-old-title` anchor breaks on every rename.
- **Date** `@MMDD` is required; unknown → the day the line first appeared in git (recipe step 2 in [adr_convert.md](../vibe++/adr_convert.md)).
- Fields with no slot above (privacy, go-live …) keep their own label, just before Prev/Ck.
- **Link, don't copy.** Name the test, file or command. Implementation details live in code and git.
- **🏛️ tier** = foundational and hard to reverse (data format, security boundary, public interface, main stack). Only those require Ctx, Alt, Effects and Lock-in. Expect a few per project, not dozens.
- To list a decision in the KB pattern index, add `- **pattern**: <name>`.

## ❓ Open questions
- Unknowns worth naming. The next thing to decide.
