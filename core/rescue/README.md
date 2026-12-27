# 💾 core/rescue — plug it in (1 page)
_Android lib module `:rescue`, pkg `appkit.rescue` · y + how it decides ➡ [adr D-013](../../adr.md#d-013)_

**Wh u get:** a damaged database file is kept, evy readable row + wh th copy o th last start hs comes back, 1 popup says so. Wo it: Android deletes th file + starts empty, wo a word.

## 5 steps
1. `git subtree pull` ➡ kit ≥ 0.7.0 · `android/settings.gradle.kts`: `include(":rescue")` + `project(":rescue").projectDir = file("../appkit/core/rescue")` · app: `implementation(project(":rescue"))` · catalog needs `room-runtime` · `robolectric` · `junit` (a locked app: `./gradlew :app:dependencies --write-locks` only if th build asks)
2. **Table list** (example = cali's 13 tables, ckd against its schema 10 ➡ paste, then ck it yourself):
```kotlin
private val DAY = Regex("\\d{4}-\\d\\d-\\d\\d")
val TrainingRescue = DbRescue("cali.db", listOf(                                   // parents 1st
    Table("session", key = listOf("source", "code"), id = "id",
        clean = { r, _ -> r.takeIf { (it["date"] as? String)?.matches(DAY) == true } }),
    Table("set_log", id = "id", refs = mapOf("session_id" to "session")),
    Table("move_log", id = "id", refs = mapOf("session_id" to "session")),
    Table("pain_event", id = "id", refs = mapOf("session_id" to "session", "set_id" to "set_log")),
    Table("gate_state", key = listOf("rung")), Table("progress", key = listOf("rung")), Table("pair", key = listOf("a", "b")),
    Table("user_constraint", id = "id"),
    Table("character", key = listOf("id"), neverDeleted = true), Table("meso", key = listOf("n"), neverDeleted = true),
    Table("plan_day", key = listOf("kind")), Table("meso_goal", key = listOf("n", "id")),
    Table("draft", key = listOf("id"), fromCopy = false),                          // th training i flight: a copy o it = old news
), counts = listOf("SELECT count(*) FROM session"), tag = "cali")                    // = th numbers i ur popup
```
3. `Room.databaseBuilder(…, "cali.db").openHelperFactory(TrainingRescue.factory(context))` · tsts w anoth file name = untouched
4. **Popups** (ur own look + words): `pending` (StateFlow, set once th db is open) ≠ null ➡ "file was damaged, back again: `counts[0]` trainings" (+ `lost` > 0 ➡ say so) · closed ➡ `seen(ctx)` off th main thread · `brokenNow` = true ➡ "restart th app" ➡ `restart(ctx)` · share btn if `file` ≠ null: `zip(ctx, report, File(cacheDir, "share/x.zip"))` + FileProvider (`<cache-path name="share" path="share/"/>`)
5. **Tst on ur real tables**: fill ➡ start twice (2nd = copy) ➡ overwrite th file w noise ➡ start ➡ evything there + `report(ctx)` · copy omm's `DbRescueTest` · on an emulator: `bin/crash_hunt.py … files` (omm) as a model

## wh u decide per table
| | set it when | else |
|---|---|---|
| `key` | columns say "same thing" (≠ an auto number) | rows told apart by `id` |
| `id` + `refs` | auto numbers · children point 2 them | children end up under th wrong parent aftr a fresh start |
| `neverDeleted` | th app nvr deletes there ➡ a missing row = lost, even i a healthy-looking file | no alarm · aftr damage a row deleted since th last start can come back |
| `both` = **wh counts as newer** | th kit goes by th order o th files, nvr by a time stamp (a phone clock can go back) · only wh that's unclear it asks u: join 2 txts, take th higher number … | th row i th db stays |
| `clean` | throw out nonsense fr a damaged page (date · id pattern) · an older file (`version`): fill a new column, rename 1 | kept as it is · new column = th table's default, else 0 / "" |
| `fromCopy = false` | a state th goes stale | comes back fr th copy 2 |

- **Migration renames keys o a `neverDeleted` table?** open th db ➡ `if (due(ctx))` wait til nxt start ➡ `forgetCopy(ctx)` ➡ rename
- **New column / table** ➡ ck `clean` + th list: a table not listed is nvr brought back (a tst: list = th entities i `schemas/N.json`)
- **Limits:** gone = written since th last start **and** on th damaged spot · same key used again b4 a rescue came thru ➡ th new row stays, `lost` counts th old one, th kept file still hs it · `*.kept-*` files r nvr cleaned up (small)
- 🔒 names on phones: `<db>_good.db` · `<db>_rescue.txt` · `<db>.broken-*` / `.kept-*` ➡ nvr change
