package de.strix.marxversion

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.coroutines.CoroutineContext

/** 🧪 effect ctx 4 evy compose rule (#390) · dflt = Unconfined ➡ an effect resuming aftr `withContext(Default)` runs on th worker
 *  (prod: AndroidUiDispatcher ➡ alw main) · Standard = queued, th tst env runs it on main · EffectThreadTest guards it
 *  (swap in `EmptyCoroutineContext` ➡ it goes red) */
val effectRule: CoroutineContext get() = StandardTestDispatcher()

class AppProbe(app: android.app.Application) : androidx.lifecycle.AndroidViewModel(app)

/** 🧪 th app whose db + prefs th SCREEN uses · androidx keeps th 1st app it sees i a static factory (1 app per process on a fon) ➡ i th
 *  2nd tst class o a JVM MainActivity's AppVm still holds th 1st class's app ➡ rows put i2 `getApplicationContext()` were nvr seen (#840) */
fun uiApp(): MarxApp = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(
    androidx.test.core.app.ApplicationProvider.getApplicationContext()).create(AppProbe::class.java).getApplication()
