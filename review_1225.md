# 🛡️ review_1225 — whole repo: code + secu (#717)
_@1225 · Rosa · scope = evy tracked file (app · `server/` · `bin/` · CI · `appkit/` vendored) · 3 reviewer passes (scripts + server + CI · app correctness · tst gaps) + my own secu read + tools · fixed = ours + reversible + tst-proven · rest = listed_

## top 5
1. 🔑 **release key = th box's debug keystore, backup still open** ([todo](todo_omm.md) `🦠🔑 keystore`) · key lost ➡ no update installs, evy user must uninstall (= their marks · notes · streak gone) · only 🦠 can do it (KeePass note + 1 offline copy) · **high**
2. 📦 **updater takes an apk wo a hash** (`appkit/…/Update.kt:305`: `sha256 == null` ➡ no check · th re-read aftr a 404 takes any apk, no version check) · Android's same-key rule still stops foreign code ➡ worst case = downgrade / broken file, not a takeover · **med** · appkit's file ➡ M8 routes
3. 🔒 **Matrix pw + token: privacy txt ≠ code** · `datenschutz.md:20` "beides nur auf deinem Handy" + `notes.md:220` "pw lives i Android Keystore" · real: plain i DataStore + inside th Google backup (`backup_rules.xml`, wanted: D-081 restores th account fr it) · **med** · 🦠's wording call ➡ ❓ below
4. ✔️ **counter API: 6 holes closed** (`001ba35`) · limiter nvr forgot a client · IPv6 = no limit · 1 bad request = a dead thread · 1 failed write = evy later write dead til restart · no cap on rows · **live only aftr ops rebuilds `omm-api`**
5. ✔️ **app: 12 fixes, CI green again** (`f724f61` + pt4) · dead token + N parallel loads = N accounts · tsts posted 2 th LIVE counter · ♿ nameless Amen card (CI 1700 red) · Kreis re-nav on rotate · Plans NPE · + scripts: `andacht.py --redo --plans X` wiped evy oth plan (`44811df`)

## ❓ 4 🦠
- privacy txt: say "stays on ur fon + i ur own Google backup" (rec, 1 line i `datenschutz.md` + `notes.md`) · o keep th txt + drop th account fr th backup (= no restore on a new fon, undoes D-081) ❓
- counter cap 50 000 readers / day ([D-117](adr.md)) · today's real number: `curl -s https://scagent.de/omm/api/v1/stats` ➡ `readers_today` (3 @1225) · keep · lower · none ❓
- leave a Kreis while offline: th app drops it locally even if th server nvr heard (u stay a member, get no msgs) · keep (rec: simple, re-join heals) · o block th leave til online ❓

## tools
| tool | scope | result |
|------|-------|--------|
| gitleaks | full history, 554 commits | **0 leaks** · work tree: 5 hits, all git-ignored files (not i th repo) |
| trivy fs (vuln · misconfig · secret) | repo | `gradle.lockfile` 0 vulns · `server/Dockerfile` 1 LOW (no HEALTHCHECK, compose hs one) |
| deps | npm / pip | none i th repo (server = stdlib only) · gradle = lockfile, scanned above |
| ruff 0.17.4 · bandit · pytest-cov | `server/` | ✔️ · rc 0 · 15 tsts, cov 95 % |
| Android lint · unit suite | `android/` | 0 warnings · 266 tsts, 0 red, 19 skipped |
| `test_bin.py` · `check_langs.py` | `bin/` | 99 ✔️ · 11 langs ✔️ |
| shellcheck | `bin/*.sh` | 13 warnings, 3 real (2 fixed: `gpu_night.sh`) |
| live headers | download page | HSTS ✔️ · nosniff ✔️ · referrer ✔️ · **no CSP / frame-ancestors** (ops) |
| 🦊 critic | th order's diff (th tool reads diffs, not a tree) | run 1 🔄 "fixes wo a tst" ➡ pt4 adds them · run 2 ➡ phase log i `blast_1223.md` |

## ✔️ fixed (ours · reversible · tst-proven)
| wh | where | sev | fix + proof |
|----|-------|-----|-------------|
| rate limiter kept evy client 4ever (only empty queues were dropped) | `server/omm_api.py` Limiter | med | forgets idle clients, ≤ 10 000 held · `test_idle_ips_are_forgotten` |
| IPv6: 1 home line = 2^64 addresses = no limit | `rate_key` | med | counted per /64 · `test_ipv6_counts_per_64` |
| headers sent, body nvr ➡ thread held 4ever | handler | med | 10 s socket timeout · `test_stalled_body_gets_dropped` |
| bad `Content-Length` / deep JSON = dead thread, no answer | handler | low | 400 · 2 tsts |
| failed write left th store inside `BEGIN` ➡ evy later write dead til restart | `Store._write` | med | ROLLBACK · sqlite error = 503 · `test_failed_write_does_not_brick_the_store` |
| no cap: 3.6 M rows / day / IP on th shared disk | `Store` | med | ≤ 50 000 new readers a day, then 429 ([D-117](adr.md) ❓) · 2 tsts (incl. restart) |
| dead token + N parallel loads ➡ N accounts, 1 kept, rest orphans | `Matrix.SessionGate` (was `AppVm.session`) | med | 1 caller at a ti · `deadToken_manyCallersAtOnce_oneNewAccount` (red wo th lock: 8 accounts) + 2 more |
| display names w bidi / control chars flipped th real id next 2 them | `Matrix.cleanName` | low | stripped, cut at 40 · `namesLoseBidiAndControlChars` |
| 1 broken event blanked a whole chat page | `Matrix.commentPage` · `timeline` | low | skip th 1 · `oneBrokenEventDoesNotBlankThePage` |
| mxc server part matched `..` · cache names cd collide · 1 shared part file | `Matrix.MXC` · `mediaName` · `media` | low | host name only · own part file, alw removed · `mxcServerIsAHostName_notAPath` · `mediaLeavesNoPartFileBehind` |
| UI tsts posted reads 2 th LIVE counter API | `Community.base` | med | off i tsts · `CommunityTest` 4 |
| ♿ Today card = nameless button til its bitmap arrived (CI 1700 red, runner only) | `ui/Cards.kt` | med | th card says its quote itself · `CardNameTest` (red wo fix) · CI 1704 ✅ |
| rotate / dark flip aftr a Kreis link ➡ back on th Kreis tab | `MainActivity.kt` | low | counter consumed · `kreisLinkOpensTheTabOnce_notAgainOnRotate` (red wo fix) |
| cold Plans tab: NPE on an unlocked plan | `Plan.lockedFor` | med | `planWithoutALockIsNeverLocked` |
| Kreis notification id cd replace th daily nudge / update notification | `kreisNotifId` | low | slots 1000+ · `notifSlotPerKreisNeverHitsAnotherNotification` |
| empty old Kreis: 1st msg nvr announced | `firstSeenMark` | low | `emptyOldKreisStillGetsItsMark` (th mark fn + Prefs, **not th worker run** — `KreisWorker` = tst gap below) |
| ⚡ evy page turn = a new `Settings` ➡ 21 screens recomposed (root 1st) + plan-unlock flow re-ran | `Prefs.readPos` (own flow) | med (perf) | pt5 · `aPageTurnDoesNotChangeSettings` |
| 1 bad date row crashed th badge + plan-unlock flows (run fr app start) | `logic/Daily.kt` `readDates` · `dateOrNull` | low | pt5 · `aBadDateRowIsSkippedNotACrash` |
| 2 quick shares wrote th same `marx.png` | `ui/Share.kt` `shareFile` | low | pt5 · own file per share, > 1 h swept · `everyShareGetsItsOwnFile_oldOnesGo` |
| plan wo days = crash on Today | `planIndex` | low | `planWithoutDaysIsFinishedNotACrash` |
| page turn + 🎧 follow ➡ index past th last page | `ui/ReadScreen.kt` `turned` | low | bounds asked again aftr th animation · `pageTurnNeverLeavesTheBook` (th clamp, **not th race itself**) |
| time wheel i th fon's digits (٠٧ next 2 a 07:00 row) | `twoDigits` | low | `timeWheelDigitsIgnoreTheFonsLocale` |
| `andacht.py --plans X --redo` wiped evy oth plan's Andachten (hours o GPU) | `bin/andacht.py` | **high** (data) | drops only X, swap via tmp · `Andacht` 2 tsts |
| `GPU_UNTIL` alr past today ➡ gave up at th 1st busy check | `bin/gpu_night.sh` | low | = tomorrow · tst (old script = red) |
| failed `book_web.py` still uploaded its half-built dir · failed upload ended th ship aftr th apk was live | `bin/lib.sh` `publish_done` | med | no upload o a broken build · said w th retry cmd · `PublishHook` 3 |

_not tst-proven, hardening only (no behaviour change seen):_ `book.html` `?v=valueOf` (no JS runner i CI) · `Content.loaded` `@Volatile`

## 📋 listed — ours, open (➡ 🔵 i [todo](todo_omm.md))
| wh | where | sev | fix |
|----|-------|-----|-----|
| ~~note draft lost on rotate~~ | `ui/VerseView.kt:457` | — | **not a bug**: th editor saves on focus loss ➡ words survive · `noteDraftSurvivesARotate` (green wo any fix, kept as guard) |
| 2 HTTPS calls per page turn, no debounce | `pageSeen` | low | batch / debounce |
| search snippet folds per char on th main thread | `BookSearch.snippet` | low | reuse th folded copy |
| audiobook: nxt-chapter queue built on th main thread · controller not released / old-lang book keeps playing wh th manifest is null | `BookPlayer` | low | off main · release i th null path |
| daily notification drifts 1 h on a DST change | `Reminder` | low | re-arm on `TIMEZONE_CHANGED` |
| pack download: no size cap, no zip-entry cap (sha pinned, own server) | `VoicePack` · `AudioBook` | low | cap + entry count |
| `unicode_escape` trick breaks on a literal `\uXXXX` i a UI string ◦ | `notes.py:29` · `check_langs.py:50` · `translate.py:106` | low | real Kotlin-string parser |
| 3 scripts lost their exec bit (git 100644) | `translate.py` · `frac.py` · `eggs.py` | low | `chmod +x` (they run via `python3`, so 0 impact today) |
| non-atomic multi-file writes · a cut last jsonl line crashes th resumable tools ◦ | `split.py` · `frac.py` · resumable `*.py` | low | tmp + rename · skip a bad last line |
| counter API rest: `Server:` header names th Python version · PUT = 501 HTML · GET `/stats` wo limit | `server/omm_api.py` | low | `server_version` · JSON 405 |
| dead code | `setCommunity` · `milestoneHit` · `strikes()` · `Matrix.comments()` · `andachtId` · ds `HookPostIt` `MarxVoice` `StampRow` `SuggestChip` · `lib.sh md()` · `sbom.py --version-stamp` · `eggs.py --no-png` | low | rm aftr 1 grep each (not removed blind) |
| tst gaps: hostile zip i `installZip` · `Prefs` corrupt store · `deleteAccount` only i `-Plive` · `KreisWorker` · deep-link intents · Db v1 migration · i18n files nvr decoded i a tst | `android/app/src/test` | med | 10 tsts 2 write: UpdateApkVerification (appkit) · DownloadRangeEdgeCases · GoneReReadNeverDowngrades (appkit) · InstallZipHostile · PrefsCorruptStore · MatrixHostileEvents (partly done) · MxcAndMediaGuards (done) · KreisWorker · DeleteAccountFlow · DeepLinkIntent |
| weak tsts: `verseOfDayIsStablePerDay` compares w itself · `tierFalls1PerDay` asserts inside an `if` · `modeFlipsBeforeStored` skipped on CI · time-based `DownloadTest` | same | low | rewrite th 4 |

_◦ = reviewer's claim, read but not reproduced by me_

## 📮 oth crews (M8 routes)
| wh | where | sev | who |
|----|-------|-----|-----|
| rebuild `omm-api` ➡ pt1 goes live | VPS stack | med | ops |
| no CSP / `frame-ancestors` on th download + book pages | Caddy | low | ops |
| Matrix reg token ships i th public APK (accepted i adr) ➡ signup burst only stopped by f2b | Caddy / homeserver rate limit | med | ops |
| CI: `pull_request` + `secrets: inherit`, no `permissions:` block · `@v1` = a tag th can move | `am0/ci` `app.yml` + our `ci.yml:13,20,30` | med | ops (ci) |
| nightly: pip-audit step skipped silently 4 `omm-api` | `am0/ci` | low | ops (ci) |
| no `distributionSha256Sum` · no `verification-metadata.xml` | gradle wrapper | low | appkit (same 4 evy app) |
| updater: no-hash apk accepted · re-read aftr 404 takes any apk · unbounded download | `appkit/core/selfupdate` `Update.kt` | med | appkit |
| `RELEASE_KEY` not wired (release = debug key) | `apptool` · gradle | high | appkit + 🦠 (top 1) |
| ship exits 1 aftr page + tag r live if GitHub is slow, no "GitHub only" re-run ◦ | `appkit/tool/apptool:282` | low | appkit |
| `test_apptool.sh` runs i no CI | `appkit/tool` | low | appkit |
| aapt2 glob miss ➡ `"code": 0` i `version.json` ◦ | `appkit/tool/apptool.sh:21` | low | appkit |
