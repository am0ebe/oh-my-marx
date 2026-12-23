① new: QA pass done (4 audits + e2e 18/18) ➡ 4 fix commits local (🐛 notif · ♿ a11y · 💥 crash paths · ⚡ perf) · 260 tsts green · ❌ not pushed, no DEV yet (cut by usage limit)
② look: [v1_gaps_1223.md](v1_gaps_1223.md) = 1-page gap list
③ ⏱ 🦠 now: 0 min · fon sesh sheet (≤ 15 min) = not written yet
④ ❓ none yet (picks = v1_gaps § 🦠 picks, all hv a rec)
⑤ nxt: translate 6 new strings × 11 ➡ push ➡ CI ➡ txt fixes ➡ DEV build ➡ fon_sesh_1223.md

## phase log
- 1 🔍 gap list · 52d6eac · — · 🦊 not run
- 2 🧪 QA: baseline 255 unit + 82 py ✔️ · lint 0 new · Matrix e2e vs live 18/18 · audits: a11y 18 · crash 11 · txt 26 · perf 15 findings
- 3a 🐛 Kreis photo notif · 2e5ea91 · KreisTest ✔️
- 3b ♿ a11y · 83129ea · BookUi + ReaderGesture + DesignGuard ✔️
- 3c 💥 crash paths · 1b5f9a6 · CrashPathsTest 2 + MatrixTest ✔️
- 3d ⚡ perf · 5c06ef0 · full run 260 ✔️ · lint ✔️ · 🦊 not run on any phase yet

## left (order)
- 🌍 6 new EN strings need 11 langs b4 push (else CI langs red): "🖼️ Photo" · "Pause" · "Play" · "Next paragraph" · "Edit note" · "Language" ➡ hand rows i `data/i18n/*.jsonl` + `bin/translate.py --export-only` + `bin/check_langs.py`
- ✍️ txt audit fixes (not started): dup badge "Normalarbeitstag" · "Wäschen" · "Found a circle" · comment ⬄ note · page "German audiobook" + 7-lang line · README list break · /k/ page German-only
- 🧪 not done: lang-flip tst · live photo round-trip · `matrix_e2e.py --app` aftr UI changes · `--cleanup 1223` (2 e2e accts + Kreis hqap9v still on th server) · stale v1_checks ⓪ boxes
- 🎨 design polish: Today hero week row contrast on light feast themes (a11y #9) = not started
- 🔵 2 file (perf, not built): R8 off i release + DEV = debug build (what 🦠 feels ≠ stable) · baseline profile · verses.json 4 MB b4 1st frame · splash · card bitmap cache
- 🦊 critic per phase (`-b cea32ef`) · DEV build + deploylog · fon_sesh_1223.md · report 2 M8
