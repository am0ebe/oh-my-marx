package de.strix.marxversion

import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.coroutines.CoroutineContext

/** 🧪 effect ctx 4 evy compose rule (#390) · dflt = Unconfined ➡ an effect resuming aftr `withContext(Default)` runs on th worker
 *  (prod: AndroidUiDispatcher ➡ alw main) · Standard = queued, th tst env runs it on main · EffectThreadTest guards it
 *  (swap in `EmptyCoroutineContext` ➡ it goes red) */
val effectRule: CoroutineContext get() = StandardTestDispatcher()

/** ⏰ #869: write prefs fr a tst's main thread aftr th app wrote some · NOT `runBlocking`: th vm's own writes run on Main ➡ 1 still i flight
 *  holds th store, main is blocked waiting 4 it = hangs 4ever (PageSideTest `@After` held tow's heavy lock 5 h)
 *  ➡ th looper keeps running while we wait · 30 s, then red · `prefs` = a param: `rule.activity` only works on main, th block runs on IO */
fun writePrefs(prefs: de.strix.marxversion.data.Prefs, block: suspend de.strix.marxversion.data.Prefs.() -> Unit) {
    val job = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { prefs.block() }
    val end = System.nanoTime() + 30_000_000_000
    while (!job.isCompleted) {
        check(System.nanoTime() < end) { job.cancel(); "prefs write still waiting aftr 30 s" }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(5)
    }
    kotlinx.coroutines.runBlocking { job.await() }   // done alr · rethrows its error
}

class AppProbe(app: android.app.Application) : androidx.lifecycle.AndroidViewModel(app)

/** 🧪 th app whose db + prefs th SCREEN uses · androidx keeps th 1st app it sees i a static factory (1 app per process on a fon) ➡ i th
 *  2nd tst class o a JVM MainActivity's AppVm still holds th 1st class's app ➡ rows put i2 `getApplicationContext()` were nvr seen (#840) */
fun uiApp(): MarxApp = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(
    androidx.test.core.app.ApplicationProvider.getApplicationContext()).create(AppProbe::class.java).getApplication()
