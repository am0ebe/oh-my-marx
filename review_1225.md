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
| ruff 0.17.4 · bandit · pytest-cov | `server/` | ✔️ · rc 0 · 18 tsts, cov 95 % |
| Android lint · unit suite | `android/` | 0 warnings · 278 tsts, 0 red, 19 skipped |
| `test_bin.py` · `check_langs.py` | `bin/` | 101 ✔️ · 11 langs ✔️ |
| shellcheck | `bin/*.sh` | 13 warnings, 3 real (2 fixed: `gpu_night.sh`) |
| live headers | download page | HSTS ✔️ · nosniff ✔️ · referrer ✔️ · **no CSP / frame-ancestors** (ops) |
| 🦊 critic | th order's diff (th tool reads diffs, not a tree) | run 1 🔄 "fixes wo a tst" ➡ pt4 adds them · run 2 🔄 "backlog + phase log missing" ➡ phase log i `blast_1223.md` + todo 🔵 · run 3 🔄 "limiter 'held ≤ 10 000' only true 4 idle clients · docs out o sync" ➡ pt6 hard cap + tst, docs rewritten · run 4 🔄 "pt8's CI unread but ① says green · D-118 said 17 server tsts · this row stopped at run 2" ➡ fixed i pt9 |

## ✔️ fixed (ours · reversible · tst-proven)
_th tst named i a row proves th rule, 2 rows say where it stops short (page-turn race · th Kreis notification post)_
| wh | where | sev | fix + proof |
|----|-------|-----|-------------|
| rate limiter kept evy client 4ever (only empty queues were dropped) | `server/omm_api.py` Limiter | med | forgets idle clients + hard cap (pt6): table full o live clients ➡ a new one waits, known go on · `test_idle_ips_are_forgotten` · `test_table_is_capped_hard` |
| `Server:` header named th exact Python version · own errors = an HTML page echoing th request | handler | low | pt6 · `omm/1` only · JSON, status phrase only · `test_own_errors_are_json_and_say_no_python_version` |
| GET `/v1/stats` hd no rate limit | handler | low | pt6 · 600 / client / min, own count (writes stay 120) · `test_stats_reads_are_rate_limited_health_is_not` |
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
| empty old Kreis: 1st msg nvr announced | `firstSeenMark` | low | `emptyOldKreisStillGetsItsMark` + pt6: th worker's rule as a pure fn (`kreisLook`) · `workerAnnouncesTheNewestMsgOfOthersOnce` (wh is said · where th mark goes · twice = once) — th notification post itself = fon only |
| ⚡ evy page turn = a new `Settings` ➡ 21 screens recomposed (root 1st) + plan-unlock flow re-ran | `Prefs.readPos` (own flow) | med (perf) | pt5 · `aPageTurnDoesNotChangeSettings` |
| 1 bad date row crashed th badge + plan-unlock flows (run fr app start) | `logic/Daily.kt` `readDates` · `dateOrNull` | low | pt5 · `aBadDateRowIsSkippedNotACrash` |
| pack unzip: th hash pins th zip, not wh it unpacks 2 (a small zip cd fill th fon) | `data/VoicePack.kt` `installZip` | low | pt6 · ≤ 256 MB + ≤ 10 000 files (real max 55 MB / 321) · `InstallZipHostileTest` 7 (bomb · too many · `../` names · bad hash · junk · cut link) |
| invite link: any script's letters passed · empty code still showed th card w a Join btn | `inviteCode` | low | pt6 · A-Z 0-9, 4-8 · `inviteLinkShowsACleanCode_andOnlyAsks` (real app) |
| book link: `ohmymarx://b/1,1<junk>` opened th reader (front o th path matched) | `ui/BookLink.kt` `bookId` | low | pt6 · whole path = an id · `junkLinksOpenTheAppAndNothingElse` (9 links, real app · red b4 th fix) + `bookLinkOpensThatPassage` |
| 2 quick shares wrote th same `marx.png` | `ui/Share.kt` `shareFile` | low | pt5 · own file per share, > 1 h swept · `everyShareGetsItsOwnFile_oldOnesGo` |
| plan wo days = crash on Today | `planIndex` | low | `planWithoutDaysIsFinishedNotACrash` |
| page turn + 🎧 follow ➡ index past th last page | `ui/ReadScreen.kt` `turned` | low | bounds asked again aftr th animation · `pageTurnNeverLeavesTheBook` (th clamp, **not th race itself**) |
| time wheel i th fon's digits (٠٧ next 2 a 07:00 row) | `twoDigits` | low | `timeWheelDigitsIgnoreTheFonsLocale` |
| `andacht.py --plans X --redo` wiped evy oth plan's Andachten (hours o GPU) | `bin/andacht.py` | **high** (data) | drops only X, swap via tmp · `Andacht` 2 tsts |
| `GPU_UNTIL` alr past today ➡ gave up at th 1st busy check | `bin/gpu_night.sh` | low | = tomorrow · tst (old script = red) |
| 1 `\u2014` i a UI string = traceback i `check_langs` (CI langs job) · `translate` · `notes` (same decode 1-liner ×3, dies above U+00FF) | `bin/ktstr.py` (new, shared) | low | pt6 · 1 decoder · `KotlinStrings` 2 · same output as b4 on all 1 448 real strings (compared) |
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
| pack download itself: no size cap on th zip (sha pinned, own server · unpack is capped now) | `VoicePack` · `AudioBook` | low | refuse > manifest `bytes` |
| 3 scripts lost their exec bit (git 100644) | `translate.py` · `frac.py` · `eggs.py` | low | `chmod +x` (they run via `python3`, so 0 impact today) |
| non-atomic multi-file writes · a cut last jsonl line crashes th resumable tools ◦ | `split.py` · `frac.py` · resumable `*.py` | low | tmp + rename · skip a bad last line |
| dead code | `setCommunity` · `milestoneHit` · `strikes()` · `Matrix.comments()` · `andachtId` · ds `HookPostIt` `MarxVoice` `StampRow` `SuggestChip` · `lib.sh md()` · `sbom.py --version-stamp` · `eggs.py --no-png` | low | rm aftr 1 grep each (not removed blind) |
| tst gaps left: `deleteAccount` only i `-Plive` · Db v1 migration · i18n files nvr decoded i a tst · download range edge cases | `android/app/src/test` | med | o th 10 named: done pt4-6 = InstallZipHostile · PrefsCorruptStore (`brokenSettingsFileStartsFresh_andWritesWorkAgain`) · DeepLinkIntent · KreisWorker (its rule) · MxcAndMediaGuards · MatrixHostileEvents (partly) · open = DeleteAccountFlow · DownloadRangeEdgeCases · appkit's 2 (UpdateApkVerification · GoneReReadNeverDowngrades) |
| weak tsts, 2 o 4 left: `modeFlipsBeforeStored` skipped on CI · time-based `DownloadTest` (done pt8: `tierFalls1PerDay` asserts unconditional + guards its fixture · new `verseOfDayChangesWithTheDay_notWithTheCall` — found: a year = ~199 dif quotes o 271, a draw w repeats ➡ idea i todo 💭) | same | low | rewrite th 2 |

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
